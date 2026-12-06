
package com.energystart.prod.service;

import com.energystart.prod.dto.PropertyUserResponse;
import com.energystart.prod.dto.WorkOsUserResponse;
import com.energystart.prod.energy.EnergyMeter;
import com.energystart.prod.energy.EnergyMeterReading;
import com.energystart.prod.energy.EnergyReport;
import com.energystart.prod.model.Property;
import com.energystart.prod.repos.EnergyMeterReadingRepo;
import com.energystart.prod.repos.EnergyMeterRepo;
import com.energystart.prod.repos.EnergyReportRepo;
import com.energystart.prod.repos.PropertyRepo;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;

/**
 * Manages MongoDB property persistence, user authorization, and property sharing.
 */
@Service
public class PropertyService {


    private final PropertyRepo propertyRepo;
    private final EnergyReportRepo energyReportRepo;
    private final EnergyMeterRepo energyMeterRepo;
    private final EnergyMeterReadingRepo energyMeterReadingRepo;
    private final WorkOsUserService workOsUserService;

    /**
     * Initializes the dependencies required for property management.
     *
     * @param propertyRepo property repository
     * @param energyReportRepo energy report repository
     * @param energyMeterRepo energy meter repository
     * @param energyMeterReadingRepo meter reading repository
     * @param workOsUserService service used to look up WorkOS users
     */
    public PropertyService(
            PropertyRepo propertyRepo,
            EnergyReportRepo energyReportRepo,
            EnergyMeterRepo energyMeterRepo,
            EnergyMeterReadingRepo energyMeterReadingRepo,
            WorkOsUserService workOsUserService) {

        this.propertyRepo = propertyRepo;
        this.energyReportRepo = energyReportRepo;
        this.energyMeterRepo = energyMeterRepo;
        this.energyMeterReadingRepo = energyMeterReadingRepo;
        this.workOsUserService = workOsUserService;
    }

    /**
     * Creates a property with a generated UUID and grants its creator access.
     *
     * @param request property information
     * @param userId authenticated user identifier
     * @return copy of the saved property
     * @throws ResponseStatusException if the user identifier is missing or blank
     */
    public Property addProperty(Property request, String userId) {
        requireUser(userId);

        Property property = new Property(
                UUID.randomUUID().toString(),
                request.getHumanReadablePropertyId(),
                request.getPropertyName(),
                request.getStreetAddress(),
                request.getCity(),
                request.getState(),
                request.getZipcode(),
                request.getNotes()
        );

        // Grant access using the user ID from the verified token.
        property.setAuthorizedUserIds(List.of(userId));

        return copy(propertyRepo.save(property));
    }

    /**
     * Filters stored properties to those accessible to the specified user.
     *
     * @param userId authenticated user identifier
     * @return list of copies of accessible properties
     * @throws ResponseStatusException if the user identifier is missing or blank
     */
    public List<Property> getAllProperties(String userId) {
        requireUser(userId);

        // Keep the existing list behavior: show only accessible properties.
        return propertyRepo.findAll().stream()
                .filter(property ->
                        property.getAuthorizedUserIds().contains(userId))
                .map(this::copy)
                .toList();
    }

    /**
     * Retrieves an authorized property.
     *
     * @param id property identifier
     * @param userId authenticated user identifier
     * @return copy of the requested property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    public Property getPropertyById(String id, String userId) {
        return copy(requireAccess(id, userId));
    }

    /**
     * Updates editable property fields while preserving its stored ID and permissions.
     *
     * @param id property identifier
     * @param request updated property information
     * @param userId authenticated user identifier
     * @return copy of the saved property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    public Property updateProperty(
            String id, Property request, String userId) {

        Property existing = requireAccess(id, userId);

        existing.setHumanReadablePropertyId(
                request.getHumanReadablePropertyId());
        existing.setPropertyName(request.getPropertyName());
        existing.setStreetAddress(request.getStreetAddress());
        existing.setCity(request.getCity());
        existing.setState(request.getState());
        existing.setZipcode(request.getZipcode());
        existing.setNotes(request.getNotes());

        // The request cannot replace the stored ID or permissions.
        return copy(propertyRepo.save(existing));
    }

    /**
     * Deletes the property and associated reports, meters, and meter readings.
     *
     * @param id property identifier
     * @param userId authenticated user identifier
     * @return copy of the deleted property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    public Property deleteProperty(String id, String userId) {
        Property existing = requireAccess(id, userId);

        List<EnergyReport> reports = energyReportRepo.findAllByRelatedPropertyID(id);
        List<EnergyMeter> meters = energyMeterRepo.findAllByAssociatedPropertyID(id);

        List<String> reportIDs = reports.stream().map(EnergyReport::getRelatedPropertyID).toList();
        List<String> meterIDs = meters.stream().map(EnergyMeter::getID).toList();

        energyReportRepo.deleteAllByRelatedPropertyIDIn(reportIDs);
        energyMeterReadingRepo.deleteAllByAssociatedMeterIDIn(meterIDs);
        energyMeterRepo.deleteAllById(meterIDs);

        propertyRepo.delete(existing);

        return copy(existing);
    }

    /**
     * Looks up the property's authorized users in WorkOS.
     *
     * @param propertyId property identifier
     * @param requestingUserId authenticated user identifier
     * @return list of authorized user details
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    public List<PropertyUserResponse> getPropertyUsers(
            String propertyId,
            String requestingUserId) {

        // Confirm the user is authorized.
        Property property = requireAccess(
                propertyId, requestingUserId);

        List<PropertyUserResponse> users = new ArrayList<>();

        // Look up each assigned user in WorkOS.
        for (String userId : property.getAuthorizedUserIds()) {

            WorkOsUserResponse workOsUser =
                    workOsUserService.getUserById(userId);

            users.add(new PropertyUserResponse(
                    workOsUser.id(),
                    workOsUser.email(),
                    workOsUser.firstName(),
                    workOsUser.lastName()
            ));
        }

        return users;
    }


    /**
     * Looks up a WorkOS user by email and persists their ID in the authorized user list.
     *
     * @param propertyId property identifier
     * @param email email of the user receiving access
     * @param requestingUserId authenticated user identifier
     * @return information about the newly authorized user
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied or the user already has access (409)
     */
    public PropertyUserResponse shareProperty(
            String propertyId,
            String email,
            String requestingUserId) {

        // 1. Verify the requesting user has access.
        Property property = requireAccess(
                propertyId, requestingUserId);

        // 2. Find the WorkOS user by email.
        WorkOsUserResponse workOsUser =
                workOsUserService.getUserByEmail(email);

        // 3. Create a mutable copy of the assigned users.
        List<String> authorizedUsers = new ArrayList<>(
                property.getAuthorizedUserIds()
        );

        // 4. Prevent duplicate assignments.
        if (authorizedUsers.contains(workOsUser.id())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "User already has access to this property.");
        }

        // 5. Add the new user ID.
        authorizedUsers.add(workOsUser.id());

        // 6. Save the updated property in MongoDB.
        property.setAuthorizedUserIds(authorizedUsers);
        propertyRepo.save(property);

        // 7. Return the new user's information.
        return new PropertyUserResponse(
                workOsUser.id(),
                workOsUser.email(),
                workOsUser.firstName(),
                workOsUser.lastName()
        );
    }


    /**
     * Revokes property access while retaining at least one authorized user.
     *
     * @param propertyId property identifier
     * @param userIdToRemove identifier of the user losing access
     * @param requestingUserId authenticated user identifier
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied or the target user is not assigned (404) or is the final user (409)
     */
    public void removePropertyUser(
            String propertyId,
            String userIdToRemove,
            String requestingUserId) {

        // Confirm the requesting user has permission.
        Property property = requireAccess(
                propertyId, requestingUserId);

        List<String> authorizedUsers = new ArrayList<>(
                property.getAuthorizedUserIds()
        );

        // Confirm the target user belongs to this property.
        if (!authorizedUsers.contains(userIdToRemove)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User is not assigned to this property.");
        }

        // Prevent removing the final authorized user.
        if (authorizedUsers.size() <= 1) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot remove the last authorized user from a property.");
        }

        authorizedUsers.remove(userIdToRemove);

        property.setAuthorizedUserIds(authorizedUsers);
        propertyRepo.save(property);
    }




    /**
     * Finds a property by ID and authorized user ID.
     *
     * @param id property identifier
     * @param userId authenticated user identifier
     * @return matching property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    private Property requireAccess(String id, String userId) {
        requireUser(userId);

        // MongoDB checks the property ID and authorized-user list together.
        return propertyRepo
                .findByIdAndAuthorizedUserIdsContaining(id, userId)
                .orElseThrow(() -> {
                    // Preserve the existing 403 and 404 responses.
                    if (propertyRepo.existsById(id)) {
                        return new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "You do not have access to this property.");
                    }

                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Property not found.");
                });
    }

    /**
     * Requires a nonempty authenticated user identifier.
     *
     * @param userId authenticated user identifier
     * @throws ResponseStatusException if the identifier is null or blank (401)
     */
    private void requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required.");
        }
    }

    /**
     * Creates a separate property object containing its identifying fields, address, notes, and permissions.
     *
     * @param original property to copy
     * @return new property object
     */
    private Property copy(Property original) {
        Property result = new Property(
                original.getId(),
                original.getHumanReadablePropertyId(),
                original.getPropertyName(),
                original.getStreetAddress(),
                original.getCity(),
                original.getState(),
                original.getZipcode(),
                original.getNotes()
        );

        result.setAuthorizedUserIds(
                original.getAuthorizedUserIds() == null
                        ? List.of()
                        : List.copyOf(original.getAuthorizedUserIds())
        );

        return result;
    }
}

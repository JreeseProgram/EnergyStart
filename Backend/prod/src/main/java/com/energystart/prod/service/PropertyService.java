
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
 * Manages properties and access for signed-in users.
 */
@Service
public class PropertyService {


    private final PropertyRepo propertyRepo;
    private final EnergyReportRepo energyReportRepo;
    private final EnergyMeterRepo energyMeterRepo;
    private final EnergyMeterReadingRepo energyMeterReadingRepo;
    private final WorkOsUserService workOsUserService;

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
     * Creates a property and grants its creator access.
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
     * Returns copies of properties accessible to a user.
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
     * Returns a copy of a property after checking user access.
     */
    public Property getPropertyById(String id, String userId) {
        return copy(requireAccess(id, userId));
    }

    /**
     * Updates property details without changing its ID or permissions.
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
     * Deletes a property and its associated reports, meters, and readings.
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
     * Looks up the WorkOS users assigned to a property.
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
     * Adds a WorkOS user to a property by email.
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


    // Remove a user's access without leaving the property with zero users.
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




    // Check both the property ID and authorized user in the repository query.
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

    // Require a nonempty authenticated user ID.
    private void requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required.");
        }
    }

    // Return a separate object rather than exposing the repository entity directly.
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

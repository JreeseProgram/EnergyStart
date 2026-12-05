package com.energystart.prod.controller;

import com.energystart.prod.model.Property;
import com.energystart.prod.service.PropertyService;
import com.energystart.prod.dto.PropertyUserResponse;
import com.energystart.prod.dto.SharePropertyRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
/**
 * Provides REST endpoints for property management and sharing with authorized users.
 */
@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService propertyService;
    /**
     * Initializes the property controller.
     *
     * @param propertyService service used to manage properties
     */
    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }
    /**
     * Creates a property for the authenticated user.
     *
     * @param property property information
     * @param jwt authenticated user token
     * @return created property
     * @throws ResponseStatusException if authentication is missing
     */
    @PostMapping
    public Property createProperty(
            @RequestBody Property property,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.addProperty(property, requireUserId(jwt));
    }

    /**
     * Grants a user access to a property using their email address.
     *
     * @param id property identifier
     * @param request email of the user receiving access
     * @param jwt authenticated user token
     * @return HTTP 201 response containing the added user
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied or the user already has access
     */
    @PostMapping("/{id}/users")
    public ResponseEntity<PropertyUserResponse> shareProperty(
            @PathVariable String id,
            @RequestBody SharePropertyRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        PropertyUserResponse addedUser =
                propertyService.shareProperty(
                        id,
                        request.email(),
                        requireUserId(jwt)
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(addedUser);
    }


    /**
     * Removes a user from a property without removing its final authorized user.
     *
     * @param id property identifier
     * @param userId identifier of the user to remove
     * @param jwt authenticated user token
     * @return HTTP 204 response
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied or removal is not permitted
     */
    @DeleteMapping("/{id}/users/{userId}")
    public ResponseEntity<Void> removePropertyUser(
            @PathVariable String id,
            @PathVariable String userId,
            @AuthenticationPrincipal Jwt jwt) {

        propertyService.removePropertyUser(
                id,
                userId,
                requireUserId(jwt)
        );

        return ResponseEntity.noContent().build();
    }



    /**
     * Retrieves properties accessible to the authenticated user.
     *
     * @param jwt authenticated user token
     * @return list of accessible properties
     * @throws ResponseStatusException if authentication is missing
     */
    @GetMapping
    public List<Property> getAllProperties(
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.getAllProperties(requireUserId(jwt));
    }

    /**
     * Retrieves a property after verifying user access.
     *
     * @param id property identifier
     * @param jwt authenticated user token
     * @return requested property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    @GetMapping("/{id}")
    public Property getPropertyById(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.getPropertyById(id, requireUserId(jwt));
    }

    /**
     * Retrieves information about users authorized to access a property.
     *
     * @param id property identifier
     * @param jwt authenticated user token
     * @return list of authorized users
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    @GetMapping("/{id}/users")
    public List<PropertyUserResponse> getPropertyUsers(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {

        return propertyService.getPropertyUsers(
                id,
                requireUserId(jwt)
        );
    }


    /**
     * Updates property information while preserving its identifier and permissions.
     *
     * @param id property identifier
     * @param property replacement property information
     * @param jwt authenticated user token
     * @return updated property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    @PutMapping("/{id}")
    public Property updateProperty(
            @PathVariable String id,
            @RequestBody Property property,
            @AuthenticationPrincipal Jwt jwt) {

        return propertyService.updateProperty(
                id,
                property,
                requireUserId(jwt)
        );
    }

    /**
     * Deletes a property and its associated energy data.
     *
     * @param id property identifier
     * @param jwt authenticated user token
     * @return deleted property
     * @throws ResponseStatusException if authentication is missing, the property is not found, or access is denied
     */
    @DeleteMapping("/{id}")
    public Property deleteProperty(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.deleteProperty(id, requireUserId(jwt));
    }

    /**
     * Extracts the authenticated user identifier from the JWT.
     *
     * @param jwt authenticated user token
     * @return JWT subject
     * @throws ResponseStatusException if the token or subject is missing or blank
     */
    private String requireUserId(Jwt jwt) {
        if (jwt == null
                || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required.");
        }

        return jwt.getSubject();
    }

    /**
     * Converts forbidden access errors into a JSON response.
     *
     * @param exception exception raised during request processing
     * @return HTTP 403 response containing the status and message
     * @throws ResponseStatusException if the exception has a status other than 403
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handlePropertyAccessError(
            ResponseStatusException exception) {

        if (!exception.getStatusCode().equals(HttpStatus.FORBIDDEN)) {
            throw exception;
        }

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of(
                        "status", 403,
                        "message", "You do not have access to this property."
                ));
    }
}
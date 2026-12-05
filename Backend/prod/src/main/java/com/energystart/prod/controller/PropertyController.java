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
 * Handles properties and user access to them.
 */
@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    /**
     * Creates a property and grants the signed-in user access.
     */
    @PostMapping
    public Property createProperty(
            @RequestBody Property property,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.addProperty(property, requireUserId(jwt));
    }


    /**
     * Grants another WorkOS user access to a property.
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


    // DELETE - Remove a user's access to a property
    /**
     * Removes a user's access to a property.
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
     * Returns properties accessible to the signed-in user.
     */
    @GetMapping
    public List<Property> getAllProperties(
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.getAllProperties(requireUserId(jwt));
    }

    /**
     * Returns a property after checking the signed-in user's access.
     */
    @GetMapping("/{id}")
    public Property getPropertyById(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.getPropertyById(id, requireUserId(jwt));
    }


    /**
     * Lists the users who can access a property.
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
     * Updates a property without replacing its ID or user permissions.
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
     */
    @DeleteMapping("/{id}")
    public Property deleteProperty(
            @PathVariable String id,
            @AuthenticationPrincipal Jwt jwt) {
        return propertyService.deleteProperty(id, requireUserId(jwt));
    }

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

    // Return a JSON message when property access is denied.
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
package com.energystart.prod.dto;

/**
 * Carries information about a user assigned to a property.
 */
public record PropertyUserResponse(
        String userId,
        String email,
        String firstName,
        String lastName
) {

}
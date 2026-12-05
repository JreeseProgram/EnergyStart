package com.energystart.prod.dto;

/**
 * Carries the email address used to share a property.
 */
public record SharePropertyRequest(
        String email
) {
}
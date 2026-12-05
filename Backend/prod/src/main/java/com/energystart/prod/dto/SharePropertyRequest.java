package com.energystart.prod.dto;

/**
 * Represents a request to grant property access by email.
 *
 * @param email email address of the user receiving access
 */
public record SharePropertyRequest(
        String email
) {
}
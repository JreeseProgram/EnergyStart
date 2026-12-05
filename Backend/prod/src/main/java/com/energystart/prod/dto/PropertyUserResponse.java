package com.energystart.prod.dto;

/**
 * Represents an authorized property user.
 *
 * @param userId WorkOS user identifier
 * @param email user email address
 * @param firstName user first name
 * @param lastName user last name
 */
public record PropertyUserResponse(
        String userId,
        String email,
        String firstName,
        String lastName
) {

}
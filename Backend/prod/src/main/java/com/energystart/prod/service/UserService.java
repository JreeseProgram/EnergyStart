package com.energystart.prod.service;

import com.energystart.prod.model.User;
import com.energystart.prod.repos.UserRepo;
import org.springframework.stereotype.Service;


import java.util.List;

/**
 * Manages user documents stored in MongoDB.
 */
@Service
public class UserService {

    private final UserRepo userRepo;

    /**
     * Initializes the user service.
     *
     * @param userRepo repository used for user persistence
     */
    public UserService(UserRepo userRepo) {
        this.userRepo = userRepo;
    }


    // ============================================================
    // CREATE
    // ============================================================

    /**
     * Saves a user document to MongoDB.
     *
     * @param user user to save
     * @return saved user
     */
    public User addUser(User user) {
        return userRepo.save(user);
    }


    // ============================================================
    // READ - ALL USERS
    // ============================================================

    /**
     * Retrieves all user documents.
     *
     * @return list of stored users
     */
    public List<User> getAllUsers() {
        return userRepo.findAll();
    }


    // ============================================================
    // READ - ONE USER
    // ============================================================

    /**
     * Finds a user by ID.
     *
     * @param id user identifier
     * @return matching user or null if not found
     */
    public User getUserById(String id) {
        return userRepo.findById(id).orElse(null);
    }


    // ============================================================
    // UPDATE
    // ============================================================

    /**
     * Updates username and email while preserving the existing ID and role.
     *
     * @param id user identifier
     * @param updatedUser replacement user information
     * @return saved user or null if not found
     */
    public User updateUser(String id, User updatedUser) {

        User existingUser = userRepo.findById(id).orElse(null);

        if (existingUser == null) {
            return null;
        }

        // Update the existing document's editable fields.
        existingUser.setUsername(updatedUser.getUsername());
        existingUser.setEmail(updatedUser.getEmail());

        // Preserve the existing ID and role.
        return userRepo.save(existingUser);
    }



    // ============================================================
    // DELETE
    // ============================================================

    /**
     * Deletes a user document.
     *
     * @param id user identifier
     * @return deleted user or null if not found
     */
    public User deleteUser(String id) {

        User existingUser = userRepo.findById(id).orElse(null);

        if (existingUser == null) {
            return null;
        }

        userRepo.delete(existingUser);

        return existingUser;
    }

}
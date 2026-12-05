package com.energystart.prod.controller;

import com.energystart.prod.model.User;
import com.energystart.prod.service.UserService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

/**
 * Provides REST endpoints for creating, retrieving, updating, and deleting user documents.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    /**
     * Initializes the user controller.
     *
     * @param userService service used to manage users
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }


    // ============================================================
    // CREATE
    // ============================================================

    /**
     * Creates a user document.
     *
     * @param user user information
     * @return HTTP 201 response containing the saved user
     */
    @PostMapping
    public ResponseEntity<User> createUser(@RequestBody User user) {

        User createdUser = userService.addUser(user);

        return ResponseEntity.status(201).body(createdUser);
    }



    // ============================================================
    // READ - ALL USERS
    // ============================================================

    /**
     * Retrieves all stored users.
     *
     * @return list of users
     */
    @GetMapping
    public List<User> getAllUsers() {

        return userService.getAllUsers();
    }


    // ============================================================
    // READ - ONE USER
    // ============================================================

    /**
     * Retrieves a user by ID.
     *
     * @param id user identifier
     * @return HTTP 200 with the user or HTTP 404 if not found
     */
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable String id) {

        User user = userService.getUserById(id);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(user);
    }



    // ============================================================
    // UPDATE
    // ============================================================

    /**
     * Updates the username and email of an existing user.
     *
     * @param id user identifier
     * @param user updated user information
     * @return HTTP 200 with the updated user or HTTP 404 if not found
     */
    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(
            @PathVariable String id,
            @RequestBody User user) {

        User updatedUser = userService.updateUser(id, user);

        if (updatedUser == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedUser);
    }



    // ============================================================
    // DELETE
    // ============================================================

    /**
     * Deletes an existing user document.
     *
     * @param id user identifier
     * @return HTTP 200 with the deleted user or HTTP 404 if not found
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<User> deleteUser(@PathVariable String id) {

        User deletedUser = userService.deleteUser(id);

        if (deletedUser == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(deletedUser);
    }

}
/**
 * Class Name: User
 *
 * Purpose:
 * Represents a user document stored in MongoDB.
 *
 * The user's ID, username, email, and role are stored
 * in the "users" collection.
 *
 * Property access is managed through the
 * authorizedUserIds field in the Property model.
 */
package com.energystart.prod.model;


import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;




/**
 * Stores a user record in MongoDB.
 */
@Document(collection = "users")
public class User {
    @Id
    private String id;
    private String email;
    private String username;
    private String role;



    public User() {
    }
    public User(String id, String username, String email, String role) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

}

package com.aquveillance.model;

import java.time.LocalDateTime;

/** A login account. The password is only ever held as a salted hash. */
public class User {
    private int id;
    private final String username;
    private String fullName;
    private String email;
    private Role role;
    private Integer volunteerId;       // set for VOLUNTEER accounts
    private boolean active = true;
    private LocalDateTime createdOn = LocalDateTime.now();
    private LocalDateTime lastLogin;
    private String passwordHash;

    public User(String username, String fullName, String email, Role role) {
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public boolean can(Permission p) { return active && role.can(p); }

    public String getInitials() {
        String[] parts = fullName.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (first + last).toUpperCase();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public Integer getVolunteerId() { return volunteerId; }
    public void setVolunteerId(Integer volunteerId) { this.volunteerId = volunteerId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedOn() { return createdOn; }
    public void setCreatedOn(LocalDateTime createdOn) { this.createdOn = createdOn; }
    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    @Override public String toString() { return fullName + " (" + username + ")"; }
}

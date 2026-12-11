package com.aquveillance.model;

import java.time.LocalDateTime;

/** One line of the audit trail. */
public class ActivityEntry {
    private final int id;
    private final String username;
    private final String action;
    private final String details;
    private final LocalDateTime loggedAt;

    public ActivityEntry(int id, String username, String action, String details, LocalDateTime loggedAt) {
        this.id = id; this.username = username; this.action = action; this.details = details; this.loggedAt = loggedAt;
    }
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
    public LocalDateTime getLoggedAt() { return loggedAt; }
}

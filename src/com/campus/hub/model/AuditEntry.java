package com.campus.hub.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** One line of the audit log. */
public class AuditEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    private final LocalDateTime timestamp;
    private final String username;
    private final String action;
    private final String details;

    public AuditEntry(LocalDateTime timestamp, String username, String action, String details) {
        this.timestamp = timestamp;
        this.username = username;
        this.action = action;
        this.details = details;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getUsername() {
        return username;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }

    @Override
    public String toString() {
        return timestamp.withNano(0) + " | " + username + " | " + action + " | " + details;
    }
}

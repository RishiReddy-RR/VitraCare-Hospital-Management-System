package com.hospital.hms.model;

import java.time.Instant;

public final class Admin {
    private final long id;
    private final String username;
    private final String fullName;
    private final String role;
    private final Instant createdAt;

    public Admin(long id, String username, String fullName, String role, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public String getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}

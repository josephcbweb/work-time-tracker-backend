package com.worktime.tracker.dto;

import java.time.Instant;

/**
 * Data Transfer Object representing the successful user signup response.
 */
public class SignupResponse {
    private Long id;
    private String username;
    private Instant createdAt;

    public SignupResponse() {}

    public SignupResponse(Long id, String username, Instant createdAt) {
        this.id = id;
        this.username = username;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}

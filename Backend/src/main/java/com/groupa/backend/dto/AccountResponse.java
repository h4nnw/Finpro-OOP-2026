package com.groupa.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class AccountResponse {
    private UUID accountId;
    private String username;
    private Integer highScore;
    private LocalDateTime createdAt;

    public AccountResponse() {}

    public AccountResponse(UUID accountId, String username, Integer highScore, LocalDateTime createdAt) {
        this.accountId = accountId;
        this.username = username;
        this.highScore = highScore;
        this.createdAt = createdAt;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getUsername() {
        return username;
    }

    public Integer getHighScore() {
        return highScore;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}

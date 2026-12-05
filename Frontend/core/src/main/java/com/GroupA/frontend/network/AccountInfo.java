package com.GroupA.frontend.network;

public class AccountInfo {
    private String accountId;
    private String username;
    private Integer highScore;
    private String createdAt;

    public AccountInfo() {}

    public String getAccountId() {
        return accountId;
    }

    public String getUsername() {
        return username != null ? username : "";
    }

    public int getHighScore() {
        return highScore != null ? highScore : 0;
    }

    public Integer getBestTimeSeconds() {
        return highScore;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}

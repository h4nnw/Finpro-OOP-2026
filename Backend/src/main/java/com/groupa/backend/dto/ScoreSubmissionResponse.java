package com.groupa.backend.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.util.UUID;

public class ScoreSubmissionResponse {
    private UUID scoreId;
    private String playerName;
    private Integer point;
    private Integer submittedPoint;
    private boolean personalBestUpdated;
    private LocalDateTime createdAt;

    @JsonIgnore
    private boolean created;

    public ScoreSubmissionResponse() {}

    public ScoreSubmissionResponse(
        UUID scoreId,
        String playerName,
        Integer point,
        Integer submittedPoint,
        boolean personalBestUpdated,
        LocalDateTime createdAt,
        boolean created
    ) {
        this.scoreId = scoreId;
        this.playerName = playerName;
        this.point = point;
        this.submittedPoint = submittedPoint;
        this.personalBestUpdated = personalBestUpdated;
        this.createdAt = createdAt;
        this.created = created;
    }

    public UUID getScoreId() {
        return scoreId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public Integer getPoint() {
        return point;
    }

    public Integer getSubmittedPoint() {
        return submittedPoint;
    }

    public boolean isPersonalBestUpdated() {
        return personalBestUpdated;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isCreated() {
        return created;
    }
}

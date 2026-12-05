package com.GroupA.frontend.network;

public class LeaderBoardEntry {
    private String scoreId;
    private String playerName;
    private Integer point;
    private Integer submittedPoint;
    private Boolean personalBestUpdated;
    private String createdAt;

    public LeaderBoardEntry() {}

    public String getScoreId() { return scoreId; }
    public String getPlayerName() { return playerName != null ? playerName : "Unknown"; }
    public int getPoint() { return point != null ? point : 0; }
    public int getSubmittedPoint() { return submittedPoint != null ? submittedPoint : getPoint(); }
    public boolean isPersonalBestUpdated() { return personalBestUpdated != null && personalBestUpdated; }
    public String getCreatedAt() { return createdAt; }
}

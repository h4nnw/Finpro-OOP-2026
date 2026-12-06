package com.GroupA.frontend.network;

public class PlayerSession {
    private final String accountId;
    private final String username;
    private Integer bestTimeSeconds;
    private final boolean guest;

    private PlayerSession(String accountId, String username, Integer bestTimeSeconds, boolean guest) {
        this.accountId = accountId;
        this.username = username;
        this.bestTimeSeconds = (bestTimeSeconds != null && bestTimeSeconds >= 0) ? bestTimeSeconds : null;
        this.guest = guest;
    }

    public static PlayerSession guest() {
        return new PlayerSession(null, "Guest", null, true);
    }

    public static PlayerSession fromAccount(AccountInfo info) {
        if (info == null || info.getUsername().isEmpty()) {
            return guest();
        }
        return new PlayerSession(info.getAccountId(), info.getUsername(), info.getBestTimeSeconds(), false);
    }

    public String getAccountId() {
        return accountId;
    }

    public String getUsername() {
        return username;
    }

    public Integer getBestTimeSeconds() {
        return bestTimeSeconds;
    }

    public boolean isGuest() {
        return guest;
    }

    public void updateBestTime(int newBestSeconds) {
        if (newBestSeconds >= 0 && (bestTimeSeconds == null || newBestSeconds < bestTimeSeconds)) {
            bestTimeSeconds = newBestSeconds;
        }
    }
}

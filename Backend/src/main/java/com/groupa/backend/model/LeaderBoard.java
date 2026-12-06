package com.groupa.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "leaderboard")
public class LeaderBoard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "score_id")
    private UUID scoreId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", unique = true)
    @JsonIgnore
    private PlayerAccount account;

    @Column(name = "player_name", nullable = false)
    private String playerName;

    @Column(name = "points", nullable = false)
    private Integer point;

    @CreationTimestamp
    @Column(name = "date_achieved", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public LeaderBoard() {}

    public LeaderBoard(String playerName, Integer point) {
        this.playerName = playerName;
        this.point = point;
    }

    public LeaderBoard(PlayerAccount account, String playerName, Integer point) {
        this.account = account;
        this.playerName = playerName;
        this.point = point;
    }

    public UUID getScoreId() {return scoreId;}
    public void setScoreId(UUID scoreId) {this.scoreId = scoreId;}
    public PlayerAccount getAccount() {return account;}
    public void setAccount(PlayerAccount account) {this.account = account;}
    public String getPlayerName() {return playerName;}
    public void setPlayerName(String playerName) {this.playerName = playerName;}
    public Integer getPoint() {return point;}
    public void setPoint(Integer point) {this.point = point;}
    public LocalDateTime getCreatedAt() {return createdAt;}
    public void setCreatedAt(LocalDateTime createdAt) {this.createdAt = createdAt;}
    public LocalDateTime getUpdatedAt() {return updatedAt;}
    public void setUpdatedAt(LocalDateTime updatedAt) {this.updatedAt = updatedAt;}
}

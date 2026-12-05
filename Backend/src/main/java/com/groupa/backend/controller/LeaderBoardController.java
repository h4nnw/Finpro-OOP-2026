package com.groupa.backend.controller;

import com.groupa.backend.dto.ScoreSubmissionResponse;
import com.groupa.backend.model.LeaderBoard;
import com.groupa.backend.service.LeaderBoardService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/scores")
@CrossOrigin(origins = "*")
public class LeaderBoardController {

    private final LeaderBoardService leaderBoardService;

    public LeaderBoardController(LeaderBoardService leaderBoardService) {
        this.leaderBoardService = leaderBoardService;
    }

    @PostMapping
    public ResponseEntity<ScoreSubmissionResponse> createScore(@RequestBody LeaderBoard leaderBoard) {
        ScoreSubmissionResponse result = leaderBoardService.submitScore(
            leaderBoard.getPlayerName(),
            leaderBoard.getPoint()
        );
        HttpStatus status = result.isCreated() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result);
    }

    @GetMapping
    public ResponseEntity<List<LeaderBoard>> getAllScores() {
        return ResponseEntity.ok(leaderBoardService.getAllLeaderBoard());
    }

    @GetMapping("/{scoreId}")
    public ResponseEntity<LeaderBoard> getScoreById(@PathVariable UUID scoreId) {
        return leaderBoardService.getLeaderBoardByID(scoreId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<LeaderBoard>> getLeaderboard(@RequestParam(defaultValue = "10") Integer limit) {
        return ResponseEntity.ok(leaderBoardService.getLeaderboard(limit));
    }

    @GetMapping("/above/{minValue}")
    public ResponseEntity<List<LeaderBoard>> getScoresAboveValue(@PathVariable Integer minValue) {
        return ResponseEntity.ok(leaderBoardService.getLeaderBoardAboveValue(minValue));
    }

    @GetMapping("/recent")
    public ResponseEntity<List<LeaderBoard>> getRecentScores() {
        return ResponseEntity.ok(leaderBoardService.getRecentLeaderBoard());
    }

    @DeleteMapping("/{scoreId}")
    public ResponseEntity<Void> deleteScore(@PathVariable UUID scoreId) {
        if (leaderBoardService.getLeaderBoardByID(scoreId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        leaderBoardService.deleteLeaderBoard(scoreId);
        return ResponseEntity.noContent().build();
    }
}

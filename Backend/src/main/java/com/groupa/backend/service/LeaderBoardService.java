package com.groupa.backend.service;

import com.groupa.backend.dto.ScoreSubmissionResponse;
import com.groupa.backend.model.LeaderBoard;
import com.groupa.backend.model.PlayerAccount;
import com.groupa.backend.repository.LeaderBoardRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeaderBoardService {

    private static final int DEFAULT_LEADERBOARD_LIMIT = 10;
    private static final int MAX_LEADERBOARD_LIMIT = 50;

    private final LeaderBoardRepository leaderBoardRepository;
    private final PlayerAccountService playerAccountService;

    public LeaderBoardService(
        LeaderBoardRepository leaderBoardRepository,
        PlayerAccountService playerAccountService
    ) {
        this.leaderBoardRepository = leaderBoardRepository;
        this.playerAccountService = playerAccountService;
    }

    /**
     * Inserts or updates the player's single leaderboard row only if the submitted completion time beats their best.
     */
    @Transactional
    public ScoreSubmissionResponse submitScore(String rawPlayerName, Integer submittedPoints) {
        if (submittedPoints == null || submittedPoints < 0) {
            throw new IllegalArgumentException("Completion time must be non-negative");
        }

        PlayerAccount account = playerAccountService.getOrCreateAccount(rawPlayerName);
        Optional<LeaderBoard> existingOpt = leaderBoardRepository.findByAccount(account);

        if (existingOpt.isEmpty()) {
            LeaderBoard saved = leaderBoardRepository.save(
                new LeaderBoard(account, account.getUsername(), submittedPoints)
            );
            return new ScoreSubmissionResponse(
                saved.getScoreId(),
                saved.getPlayerName(),
                saved.getPoint(),
                submittedPoints,
                true,
                saved.getCreatedAt(),
                true
            );
        }

        LeaderBoard existing = existingOpt.get();
        if (submittedPoints < existing.getPoint()) {
            existing.setPoint(submittedPoints);
            existing.setPlayerName(account.getUsername());
            LeaderBoard updated = leaderBoardRepository.save(existing);
            return new ScoreSubmissionResponse(
                updated.getScoreId(),
                updated.getPlayerName(),
                updated.getPoint(),
                submittedPoints,
                true,
                updated.getCreatedAt(),
                false
            );
        }

        return new ScoreSubmissionResponse(
            existing.getScoreId(),
            existing.getPlayerName(),
            existing.getPoint(),
            submittedPoints,
            false,
            existing.getCreatedAt(),
            false
        );
    }

    public LeaderBoard createLeaderBoard(LeaderBoard leaderBoard) {
        return leaderBoardRepository.save(leaderBoard);
    }

    public Optional<LeaderBoard> getLeaderBoardByID(UUID scoreId) {
        return leaderBoardRepository.findById(scoreId);
    }

    public List<LeaderBoard> getAllLeaderBoard() {
        return leaderBoardRepository.findAll();
    }

    public List<LeaderBoard> getRecentLeaderBoard() {
        return leaderBoardRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<LeaderBoard> getLeaderBoardAboveValue(Integer minValue) {
        return leaderBoardRepository.findByPointGreaterThan(minValue);
    }

    public List<LeaderBoard> getLeaderboard(Integer limit) {
        int safeLimit = (limit == null)
            ? DEFAULT_LEADERBOARD_LIMIT
            : Math.max(1, Math.min(MAX_LEADERBOARD_LIMIT, limit));
        return leaderBoardRepository.findTopScores(PageRequest.of(0, safeLimit));
    }

    public void deleteLeaderBoard(UUID scoreId) {
        leaderBoardRepository.deleteById(scoreId);
    }
}

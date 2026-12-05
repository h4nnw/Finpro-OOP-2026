package com.groupa.backend.service;

import com.groupa.backend.model.LeaderBoard;
import com.groupa.backend.repository.LeaderBoardRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeaderBoardService {

    private final LeaderBoardRepository leaderBoardRepository;

    public LeaderBoardService(LeaderBoardRepository leaderBoardRepository) {
        this.leaderBoardRepository = leaderBoardRepository;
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
        return leaderBoardRepository.findTopScores(PageRequest.of(0, limit));
    }

    public void deleteLeaderBoard(UUID scoreId) {
        leaderBoardRepository.deleteById(scoreId);
    }
}

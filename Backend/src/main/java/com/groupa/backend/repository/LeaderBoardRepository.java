package com.groupa.backend.repository;

import com.groupa.backend.model.LeaderBoard;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;


@Repository
public interface LeaderBoardRepository extends JpaRepository<LeaderBoard, UUID> {
    List<LeaderBoard> findByPointGreaterThan(Integer minValue);

    List<LeaderBoard> findAllByOrderByCreatedAtDesc();

    @Query("SELECT s FROM LeaderBoard s ORDER BY s.point DESC")
    List<LeaderBoard> findTopScores(Pageable pageable);
}

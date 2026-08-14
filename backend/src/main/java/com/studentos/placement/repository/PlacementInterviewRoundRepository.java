package com.studentos.placement.repository;

import com.studentos.placement.entity.PlacementInterviewRound;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlacementInterviewRoundRepository extends JpaRepository<PlacementInterviewRound, Long> {

    List<PlacementInterviewRound> findByApplicationIdOrderByRoundNumberAsc(Long applicationId);

    Optional<PlacementInterviewRound> findByIdAndApplicationId(Long id, Long applicationId);

    long countByApplicationId(Long applicationId);

    List<PlacementInterviewRound> findByScheduledAtIsNotNullOrderByScheduledAtAsc();
}

package com.studentos.recommendation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, Long> {
    List<Recommendation> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, Recommendation.Status status);
    List<Recommendation> findByUserIdAndTypeAndStatusOrderByCreatedAtDesc(Long userId, Recommendation.Type type, Recommendation.Status status);
    List<Recommendation> findByUserIdOrderByCreatedAtDesc(Long userId);
}

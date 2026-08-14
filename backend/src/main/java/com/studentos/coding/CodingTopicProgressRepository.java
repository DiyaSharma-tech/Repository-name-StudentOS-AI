package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CodingTopicProgressRepository extends JpaRepository<CodingTopicProgress, Long> {

    List<CodingTopicProgress> findByUserId(Long userId);

    Optional<CodingTopicProgress> findByUserIdAndTopic(Long userId, CodingProblem.Topic topic);
}

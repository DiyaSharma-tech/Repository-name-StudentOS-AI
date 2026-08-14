package com.studentos.ai.repository;

import com.studentos.ai.entity.AIUsage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface AIUsageRepository extends JpaRepository<AIUsage, Long> {

    Optional<AIUsage> findByUserIdAndRequestDate(Long userId, LocalDate requestDate);
}

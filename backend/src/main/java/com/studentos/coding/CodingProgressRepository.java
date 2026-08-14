package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodingProgressRepository extends JpaRepository<CodingProgress, Long> {

    Optional<CodingProgress> findByUserId(Long userId);
}

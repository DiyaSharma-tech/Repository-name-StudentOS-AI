package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    // Legacy cross-module readers; resume service uses active-only variants for user-facing access.
    Optional<Resume> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    List<Resume> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserId(Long id, Long userId);

    Optional<Resume> findFirstByUserIdAndIsActiveTrueOrderByCreatedAtDesc(Long userId);

    List<Resume> findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserIdAndIsActiveTrue(Long id, Long userId);

    Optional<Resume> findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);
}

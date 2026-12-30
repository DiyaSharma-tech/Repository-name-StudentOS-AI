package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    Optional<Resume> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    List<Resume> findByUserIdOrderByUpdatedAtDesc(Long userId);

    List<Resume> findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserId(Long id, Long userId);

    Optional<Resume> findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);
}

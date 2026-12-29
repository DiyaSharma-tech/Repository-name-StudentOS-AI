package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    Optional<Resume> findFirstByUserIdAndIsActiveTrueOrderByCreatedAtDesc(Long userId);

    List<Resume> findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);

    Optional<Resume> findByIdAndUserIdAndIsActiveTrue(Long id, Long userId);

    Optional<Resume> findFirstByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(Long userId);
}

package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeFileRepository extends JpaRepository<ResumeFile, Long> {
    List<ResumeFile> findByResumeIdOrderByCreatedAtDesc(Long resumeId);
    Optional<ResumeFile> findFirstByResumeIdOrderByCreatedAtDesc(Long resumeId);
}

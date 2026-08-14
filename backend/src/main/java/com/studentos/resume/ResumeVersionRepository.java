package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeVersionRepository extends JpaRepository<ResumeVersion, Long> {
    List<ResumeVersion> findByResumeIdOrderByVersionNumberAsc(Long resumeId);
    Optional<ResumeVersion> findFirstByResumeIdOrderByVersionNumberDesc(Long resumeId);
    Optional<ResumeVersion> findByIdAndResumeId(Long id, Long resumeId);
}

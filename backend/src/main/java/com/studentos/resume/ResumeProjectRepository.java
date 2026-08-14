package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeProjectRepository extends JpaRepository<ResumeProject, Long> {
    List<ResumeProject> findByResumeIdOrderByDisplayOrderAsc(Long resumeId);
    Optional<ResumeProject> findFirstByResumeIdAndNameIgnoreCase(Long resumeId, String name);
    void deleteByResumeId(Long resumeId);
}

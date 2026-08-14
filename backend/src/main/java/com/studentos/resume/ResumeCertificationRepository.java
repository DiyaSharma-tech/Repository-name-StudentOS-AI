package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResumeCertificationRepository extends JpaRepository<ResumeCertification, Long> {
    List<ResumeCertification> findByResumeIdOrderByDisplayOrderAsc(Long resumeId);
    void deleteByResumeId(Long resumeId);
}

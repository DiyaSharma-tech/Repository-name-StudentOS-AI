package com.studentos.resume;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResumeAchievementRepository extends JpaRepository<ResumeAchievement, Long> {
    List<ResumeAchievement> findByResumeIdOrderByDisplayOrderAsc(Long resumeId);
    void deleteByResumeId(Long resumeId);
}

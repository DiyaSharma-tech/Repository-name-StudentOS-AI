package com.studentos.interview.service;

import com.studentos.interview.entity.InterviewScore;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Integrates interview performance into the Part 4 roadmap: when a mock
 * interview is completed with an overall score >= 70, the student's
 * INTERVIEW and CODING_TEST milestones are marked COMPLETED; otherwise they
 * are unlocked (AVAILABLE) for retry. Bounded write: only milestones of
 * those two categories are touched, so a single sync can never change more
 * than a handful of rows.
 */
@Service
public class RoadmapInterviewSync {

    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository milestoneRepository;

    public RoadmapInterviewSync(RoadmapRepository roadmapRepository,
                                RoadmapMilestoneRepository milestoneRepository) {
        this.roadmapRepository = roadmapRepository;
        this.milestoneRepository = milestoneRepository;
    }

    @Transactional
    public void syncFromInterview(Long userId, InterviewScore score) {
        if (score == null) {
            return;
        }
        List<RoadmapMilestone> milestones = resolveMilestones(userId, score);
        if (milestones.isEmpty()) {
            return;
        }
        boolean passed = score.getOverallScore() >= 70;
        for (RoadmapMilestone m : milestones) {
            if (m.getCategory() != RoadmapMilestone.Category.INTERVIEW
                    && m.getCategory() != RoadmapMilestone.Category.CODING_TEST) {
                continue;
            }
            if (passed) {
                m.setStatus(RoadmapMilestone.Status.COMPLETED);
                m.setProgressPercentage(100);
                m.setCompletedAt(LocalDateTime.now());
                milestoneRepository.save(m);
            } else if (m.getStatus() == RoadmapMilestone.Status.LOCKED
                    || m.getStatus() == RoadmapMilestone.Status.PENDING) {
                m.setStatus(RoadmapMilestone.Status.AVAILABLE);
                m.setProgressPercentage(Math.max(m.getProgressPercentage(), 25));
                milestoneRepository.save(m);
            }
        }
    }

    private List<RoadmapMilestone> resolveMilestones(Long userId, InterviewScore score) {
        if (score.getRoadmapId() != null) {
            List<RoadmapMilestone> byScore = milestoneRepository
                    .findByRoadmapIdOrderBySequenceAsc(score.getRoadmapId());
            if (!byScore.isEmpty()) {
                return byScore;
            }
        }
        return roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .map(roadmap -> milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId()))
                .orElse(List.of());
    }
}

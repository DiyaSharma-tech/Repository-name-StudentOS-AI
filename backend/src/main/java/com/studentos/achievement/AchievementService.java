package com.studentos.achievement;

import com.studentos.classroom.TopicProgressRepository;
import com.studentos.coding.CodingProblem;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.UserCodingProgressRepository;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapMilestoneProgressProjection;
import com.studentos.roadmap.RoadmapRepository;
import com.studentos.notification.EventNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Achievement evaluation after student actions. Rule-based and idempotent:
 * unlocking an achievement the user already owns is a no-op.
 */
@Service
public class AchievementService {

    public static final String CODE_FIRST_CLASSROOM_TOPIC = "FIRST_CLASSROOM_TOPIC";
    public static final String CODE_FIRST_ROADMAP_MILESTONE = "FIRST_ROADMAP_MILESTONE";
    public static final String CODE_ROADMAP_25_PERCENT = "ROADMAP_25_PERCENT";
    public static final String CODE_ROADMAP_50_PERCENT = "ROADMAP_50_PERCENT";
    public static final String CODE_ROADMAP_75_PERCENT = "ROADMAP_75_PERCENT";
    public static final String CODE_ROADMAP_COMPLETED = "ROADMAP_COMPLETED";
    public static final String CODE_FIRST_PROBLEM_SOLVED = "FIRST_PROBLEM_SOLVED";
    public static final String CODE_10_PROBLEMS_SOLVED = "10_PROBLEMS_SOLVED";
    public static final String CODE_50_PROBLEMS_SOLVED = "50_PROBLEMS_SOLVED";
    public static final String CODE_100_PROBLEMS_SOLVED = "100_PROBLEMS_SOLVED";
    public static final String CODE_FIRST_MEDIUM_SOLVED = "FIRST_MEDIUM_SOLVED";
    public static final String CODE_FIRST_HARD_SOLVED = "FIRST_HARD_SOLVED";
    public static final String CODE_7_DAY_CODING_STREAK = "7_DAY_CODING_STREAK";
    public static final String CODE_30_DAY_CODING_STREAK = "30_DAY_CODING_STREAK";
    public static final String CODE_RESUME_ANALYZED = "RESUME_ANALYZED";

    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository roadmapMilestoneRepository;
    private final UserCodingProgressRepository userCodingProgressRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final EventNotificationService eventNotificationService;

    public AchievementService(AchievementRepository achievementRepository,
                              UserAchievementRepository userAchievementRepository,
                              TopicProgressRepository topicProgressRepository,
                              RoadmapRepository roadmapRepository,
                              RoadmapMilestoneRepository roadmapMilestoneRepository,
                              UserCodingProgressRepository userCodingProgressRepository,
                              CodingProgressRepository codingProgressRepository,
                              EventNotificationService eventNotificationService) {
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapMilestoneRepository = roadmapMilestoneRepository;
        this.userCodingProgressRepository = userCodingProgressRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.eventNotificationService = eventNotificationService;
    }

    /**
     * Evaluates all rule-based achievements for a user after an action.
     */
    @Transactional
    public void evaluate(Long userId) {
        if (topicProgressRepository.countByUserIdAndCompletedTrue(userId) > 0) {
            unlock(userId, CODE_FIRST_CLASSROOM_TOPIC);
        }
    }

    /**
     * Evaluates roadmap-milestone achievements after a milestone completion.
     */
    @Transactional
    public void evaluateRoadmap(Long userId) {
        roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .ifPresent(roadmap -> {
                    RoadmapMilestoneProgressProjection progress = roadmapMilestoneRepository
                            .getProgressCounts(roadmap.getId(), RoadmapMilestone.Status.COMPLETED);
                    long total = progress.getTotal();
                    long completed = progress.getCompleted();
                    if (total == 0) {
                        return;
                    }
                    if (completed > 0) {
                        unlock(userId, CODE_FIRST_ROADMAP_MILESTONE);
                    }
                    int pct = (int) Math.round(completed * 100.0 / total);
                    if (pct >= 25) unlock(userId, CODE_ROADMAP_25_PERCENT);
                    if (pct >= 50) unlock(userId, CODE_ROADMAP_50_PERCENT);
                    if (pct >= 75) unlock(userId, CODE_ROADMAP_75_PERCENT);
                    if (completed == total) unlock(userId, CODE_ROADMAP_COMPLETED);
                });
    }

    /**
     * Evaluates coding-arena achievements after a successful submission.
     */
    @Transactional
    public void evaluateCoding(Long userId) {
        long solved = userCodingProgressRepository.countByUserIdAndSolvedTrue(userId);
        if (solved >= 1) unlock(userId, CODE_FIRST_PROBLEM_SOLVED);
        if (solved >= 10) unlock(userId, CODE_10_PROBLEMS_SOLVED);
        if (solved >= 50) unlock(userId, CODE_50_PROBLEMS_SOLVED);
        if (solved >= 100) unlock(userId, CODE_100_PROBLEMS_SOLVED);
        if (userCodingProgressRepository.countSolvedByDifficulty(userId, CodingProblem.Difficulty.MEDIUM) > 0) {
            unlock(userId, CODE_FIRST_MEDIUM_SOLVED);
        }
        if (userCodingProgressRepository.countSolvedByDifficulty(userId, CodingProblem.Difficulty.HARD) > 0) {
            unlock(userId, CODE_FIRST_HARD_SOLVED);
        }
        codingProgressRepository.findByUserId(userId).ifPresent(progress -> {
            if (progress.getCurrentStreak() >= 7) unlock(userId, CODE_7_DAY_CODING_STREAK);
            if (progress.getCurrentStreak() >= 30) unlock(userId, CODE_30_DAY_CODING_STREAK);
        });
    }

    /**
     * Evaluates the resume-analyzed achievement after a resume analysis.
     */
    @Transactional
    public void evaluateResume(Long userId) {
        unlock(userId, CODE_RESUME_ANALYZED);
    }

    private void unlock(Long userId, String code) {
        achievementRepository.findByCode(code).ifPresent(achievement -> {
            if (!userAchievementRepository.existsByUserIdAndAchievementId(userId, achievement.getId())) {
                UserAchievement unlock = new UserAchievement();
                unlock.setUserId(userId);
                unlock.setAchievementId(achievement.getId());
                unlock.setUnlockedAt(LocalDateTime.now());
                userAchievementRepository.save(unlock);
                eventNotificationService.achievementUnlocked(userId, achievement.getId(), achievement.getTitle());
            }
        });
    }
}

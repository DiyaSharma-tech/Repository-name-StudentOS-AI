package com.studentos.xp;

import com.studentos.classroom.Topic;
import com.studentos.auth.UserRepository;
import com.studentos.coding.CodingProblem;
import com.studentos.roadmap.RoadmapMilestone;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Single XP system for the whole application. XP is awarded exactly once
 * per (user, source, reference) triple - the (source, reference_id) pair is
 * the idempotency guard (e.g. one TOPIC_COMPLETED reward per topic).
 */
@Service
public class XpService {

    public static final String SOURCE_TOPIC_COMPLETED = "TOPIC_COMPLETED";
    public static final String SOURCE_ROADMAP_MILESTONE_COMPLETED = "ROADMAP_MILESTONE_COMPLETED";
    public static final String SOURCE_CODING_PROBLEM_SOLVED = "CODING_PROBLEM_SOLVED";
    public static final String SOURCE_STUDY_TASK_COMPLETED = "STUDY_TASK_COMPLETED";
    public static final String SOURCE_PROJECT_COMPLETED = "PROJECT_COMPLETED";
    public static final String SOURCE_PROJECT_TASK_COMPLETED = "PROJECT_TASK_COMPLETED";
    public static final String SOURCE_PROJECT_MILESTONE_COMPLETED = "PROJECT_MILESTONE_COMPLETED";

    private static final int XP_EASY = 10;
    private static final int XP_MEDIUM = 20;
    private static final int XP_HARD = 30;

    private static final int XP_MILESTONE_EASY = 20;
    private static final int XP_MILESTONE_MEDIUM = 40;
    private static final int XP_MILESTONE_HARD = 60;

    private final XpTransactionRepository repository;
    private final UserRepository userRepository;

    public XpService(XpTransactionRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    /** Serialize XP idempotency checks for the same student across concurrent requests. */
    private void lockUserForAward(Long userId) {
        userRepository.findByIdForXpAward(userId);
    }

    /**
     * Awards topic-completion XP. Idempotent: returns 0 if this user was
     * already rewarded for this topic.
     */
    @Transactional
    public int awardTopicCompletion(Long userId, Long topicId, Topic.Difficulty difficulty) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_TOPIC_COMPLETED, topicId)) {
            return 0;
        }
        int amount = amountFor(difficulty);
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(amount);
        tx.setSource(SOURCE_TOPIC_COMPLETED);
        tx.setReferenceId(topicId);
        repository.save(tx);
        return amount;
    }

    public int amountFor(Topic.Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> XP_EASY;
            case MEDIUM -> XP_MEDIUM;
            case HARD -> XP_HARD;
        };
    }

    /**
     * Awards milestone-completion XP (20/40/60 by difficulty). Idempotent:
     * returns 0 if this user was already rewarded for this milestone.
     */
    @Transactional
    public int awardMilestoneCompletion(Long userId, Long milestoneId, RoadmapMilestone.Difficulty difficulty) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_ROADMAP_MILESTONE_COMPLETED, milestoneId)) {
            return 0;
        }
        int amount = milestoneAmountFor(difficulty);
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(amount);
        tx.setSource(SOURCE_ROADMAP_MILESTONE_COMPLETED);
        tx.setReferenceId(milestoneId);
        repository.save(tx);
        return amount;
    }

    public int milestoneAmountFor(RoadmapMilestone.Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> XP_MILESTONE_EASY;
            case MEDIUM -> XP_MILESTONE_MEDIUM;
            case HARD -> XP_MILESTONE_HARD;
        };
    }

    /**
     * Awards first-solve coding XP (10/20/30 by difficulty). Idempotent:
     * a user is rewarded only once per problem (reference_id = problemId).
     */
    @Transactional
    public int awardCodingSolve(Long userId, Long problemId, CodingProblem.Difficulty difficulty) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_CODING_PROBLEM_SOLVED, problemId)) {
            return 0;
        }
        int amount = codingAmountFor(difficulty);
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(amount);
        tx.setSource(SOURCE_CODING_PROBLEM_SOLVED);
        tx.setReferenceId(problemId);
        repository.save(tx);
        return amount;
    }

    public int codingAmountFor(CodingProblem.Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> XP_EASY;
            case MEDIUM -> XP_MEDIUM;
            case HARD -> XP_HARD;
        };
    }

    @Transactional
    public int awardStudyTaskCompletion(Long userId, Long taskId, int estimatedMinutes) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_STUDY_TASK_COMPLETED, taskId)) {
            return 0;
        }
        int amount = Math.max(5, Math.min(25, estimatedMinutes / 6));
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(amount);
        tx.setSource(SOURCE_STUDY_TASK_COMPLETED);
        tx.setReferenceId(taskId);
        repository.save(tx);
        return amount;
    }

    @Transactional
    public int awardProjectCompleted(Long userId, Long projectId) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_PROJECT_COMPLETED, projectId)) {
            return 0;
        }
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(25);
        tx.setSource(SOURCE_PROJECT_COMPLETED);
        tx.setReferenceId(projectId);
        repository.save(tx);
        return 25;
    }

    @Transactional
    public int awardProjectTaskCompleted(Long userId, Long taskId) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_PROJECT_TASK_COMPLETED, taskId)) {
            return 0;
        }
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(5);
        tx.setSource(SOURCE_PROJECT_TASK_COMPLETED);
        tx.setReferenceId(taskId);
        repository.save(tx);
        return 5;
    }

    @Transactional
    public int awardProjectMilestoneCompleted(Long userId, Long milestoneId) {
        lockUserForAward(userId);
        if (repository.existsByUserIdAndSourceAndReferenceId(userId, SOURCE_PROJECT_MILESTONE_COMPLETED, milestoneId)) {
            return 0;
        }
        XpTransaction tx = new XpTransaction();
        tx.setUserId(userId);
        tx.setAmount(15);
        tx.setSource(SOURCE_PROJECT_MILESTONE_COMPLETED);
        tx.setReferenceId(milestoneId);
        repository.save(tx);
        return 15;
    }
}

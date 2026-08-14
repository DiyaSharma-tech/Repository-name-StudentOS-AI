package com.studentos.activity;

import java.util.Set;

public enum ActivityEventType {
    // Auth
    LOGIN(ActivityEntityType.USER),
    LOGOUT(ActivityEntityType.USER),
    USER_REGISTERED(ActivityEntityType.USER),

    // Profile & Goals
    PROFILE_VIEW(ActivityEntityType.PROFILE),
    PROFILE_UPDATED(ActivityEntityType.PROFILE),
    PROFILE_COMPLETED(ActivityEntityType.PROFILE),
    AI_IDENTITY_COMPLETED(ActivityEntityType.PROFILE),
    SKILL_ADDED(ActivityEntityType.SKILL),
    SKILL_UPDATED(ActivityEntityType.SKILL),
    SKILL_REMOVED(ActivityEntityType.SKILL),
    CAREER_GOAL_CREATED(ActivityEntityType.CAREER_GOAL),
    CAREER_GOAL_UPDATED(ActivityEntityType.CAREER_GOAL),

    // Resume & ATS
    RESUME_CREATED(ActivityEntityType.RESUME),
    RESUME_UPDATED(ActivityEntityType.RESUME),
    RESUME_ANALYZED(ActivityEntityType.RESUME),
    ATS_ANALYSIS_COMPLETED(ActivityEntityType.RESUME),
    PROJECT_CREATED(ActivityEntityType.PROJECT),
    PROJECT_IMPORTED(ActivityEntityType.PROJECT),
    PROJECT_COMPLETED(ActivityEntityType.PROJECT),
    PROJECT_FEATURED(ActivityEntityType.PROJECT),
    PROJECT_TASK_COMPLETED(ActivityEntityType.PROJECT),
    PROJECT_MILESTONE_COMPLETED(ActivityEntityType.PROJECT),
    PROJECT_ADDED_TO_PORTFOLIO(ActivityEntityType.PROJECT),
    PROJECT_TEAM_MEMBER_ADDED(ActivityEntityType.PROJECT),
    COMPETITION_SAVED(ActivityEntityType.COMPETITION),
    COMPETITION_JOINED(ActivityEntityType.COMPETITION),
    COMPETITION_LEFT(ActivityEntityType.COMPETITION),
    COMPETITION_TEAM_CREATED(ActivityEntityType.COMPETITION_TEAM),
    COMPETITION_INVITATION_SENT(ActivityEntityType.COMPETITION_TEAM),
    COMPETITION_INVITATION_ACCEPTED(ActivityEntityType.COMPETITION_TEAM),
    COMPETITION_PROBLEM_SELECTED(ActivityEntityType.COMPETITION),
    COMPETITION_WORKSPACE_CREATED(ActivityEntityType.PROJECT),
    COMPETITION_SUBMITTED(ActivityEntityType.COMPETITION),

    // Opportunities & Applications
    OPPORTUNITY_VIEWED(ActivityEntityType.OPPORTUNITY),
    OPPORTUNITY_SAVED(ActivityEntityType.OPPORTUNITY),
    OPPORTUNITY_UNSAVED(ActivityEntityType.OPPORTUNITY),
    OPPORTUNITY_APPLIED(ActivityEntityType.OPPORTUNITY),
    OPPORTUNITY_MATCHED(ActivityEntityType.OPPORTUNITY),
    APPLICATION_CREATED(ActivityEntityType.APPLICATION),
    APPLICATION_STATUS_CHANGED(ActivityEntityType.APPLICATION),
    APPLICATION_WITHDRAWN(ActivityEntityType.APPLICATION),

    // News
    NEWS_VIEWED(ActivityEntityType.NEWS),
    NEWS_SAVED(ActivityEntityType.NEWS),
    NEWS_UNSAVED(ActivityEntityType.NEWS),

    // Community
    COMMUNITY_VIEWED(ActivityEntityType.COMMUNITY),
    COMMUNITY_JOINED(ActivityEntityType.COMMUNITY),
    COMMUNITY_LEFT(ActivityEntityType.COMMUNITY),
    POST_CREATED(ActivityEntityType.POST),
    COMMUNITY_POST_CREATED(ActivityEntityType.POST),
    POST_VIEWED(ActivityEntityType.POST),
    POST_LIKED(ActivityEntityType.POST),
    POST_UNLIKED(ActivityEntityType.POST),
    COMMENT_CREATED(ActivityEntityType.COMMENT),
    COMMUNITY_COMMENT_CREATED(ActivityEntityType.COMMENT),

    // AI Copilot
    AI_CONVERSATION_STARTED(ActivityEntityType.AI_CONVERSATION),
    AI_MESSAGE_SENT(ActivityEntityType.AI_CONVERSATION),
    AI_FEEDBACK_SUBMITTED(ActivityEntityType.AI_CONVERSATION),

    // Recommendations
    RECOMMENDATION_VIEWED(ActivityEntityType.RECOMMENDATION),
    RECOMMENDATION_CLICKED(ActivityEntityType.RECOMMENDATION),
    RECOMMENDATION_DISMISSED(ActivityEntityType.RECOMMENDATION),
    RECOMMENDATION_SAVED(ActivityEntityType.RECOMMENDATION),
    RECOMMENDATION_COMPLETED(ActivityEntityType.RECOMMENDATION),

    // Learning, Practice & Interviews
    LEARNING_STARTED(ActivityEntityType.LEARNING),
    LEARNING_COMPLETED(ActivityEntityType.LEARNING),
    CLASSROOM_TOPIC_COMPLETED(ActivityEntityType.LEARNING),
    INTERVIEW_STARTED(ActivityEntityType.INTERVIEW),
    INTERVIEW_COMPLETED(ActivityEntityType.INTERVIEW),
    MOCK_INTERVIEW_COMPLETED(ActivityEntityType.INTERVIEW),
    CODING_PROBLEM_STARTED(ActivityEntityType.CODING),
    CODING_PROBLEM_ATTEMPTED(ActivityEntityType.CODING),
    CODING_PROBLEM_COMPLETED(ActivityEntityType.CODING),
    CODING_PROBLEM_SOLVED(ActivityEntityType.CODING),
    ROADMAP_TASK_COMPLETED(ActivityEntityType.ROADMAP),
    ROADMAP_MILESTONE_COMPLETED(ActivityEntityType.ROADMAP),
    ACHIEVEMENT_UNLOCKED(ActivityEntityType.ACHIEVEMENT),
    STUDY_PLAN_GENERATED(ActivityEntityType.STUDY_PLAN),
    STUDY_TASK_STARTED(ActivityEntityType.STUDY_TASK),
    STUDY_TASK_COMPLETED(ActivityEntityType.STUDY_TASK),
    STUDY_TASK_SKIPPED(ActivityEntityType.STUDY_TASK),
    STUDY_TASK_RESCHEDULED(ActivityEntityType.STUDY_TASK),
    WEEKLY_GOAL_COMPLETED(ActivityEntityType.WEEKLY_GOAL),
    SYSTEM_NOTIFICATION(ActivityEntityType.SYSTEM);

    private final ActivityEntityType defaultEntityType;

    ActivityEventType(ActivityEntityType defaultEntityType) {
        this.defaultEntityType = defaultEntityType;
    }

    public ActivityEntityType getDefaultEntityType() {
        return defaultEntityType;
    }

    /**
     * Events that client browser/mobile interaction can explicitly report.
     * High-value/business events MUST be generated server-side.
     */
    public static final Set<ActivityEventType> CLIENT_ALLOWED_EVENTS = Set.of(
            PROFILE_VIEW,
            OPPORTUNITY_VIEWED,
            NEWS_VIEWED,
            COMMUNITY_VIEWED,
            POST_VIEWED,
            RECOMMENDATION_VIEWED,
            RECOMMENDATION_CLICKED
    );

    public boolean isClientAllowed() {
        return CLIENT_ALLOWED_EVENTS.contains(this);
    }
}

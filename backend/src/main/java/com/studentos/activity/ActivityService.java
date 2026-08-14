package com.studentos.activity;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Central activity feed writer. Every module records user-facing events
 * here so they surface on the dashboard activity timeline.
 */
@Service
public class ActivityService {

    public static final String TYPE_TOPIC_COMPLETED = "TOPIC_COMPLETED";
    public static final String TYPE_ROADMAP_MILESTONE_COMPLETED = "ROADMAP_MILESTONE_COMPLETED";
    public static final String TYPE_CODING_SOLVED = "CODING_SOLVED";
    public static final String TYPE_RESUME_ANALYZED = "RESUME_ANALYZED";
    public static final String TYPE_AI_CHAT = "AI_CHAT";

    private final ActivityRepository repository;

    public ActivityService(ActivityRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Activity record(Long userId, String activityType, String description, Long referenceId) {
        Activity activity = new Activity();
        activity.setUserId(userId);
        activity.setActivityType(activityType);
        activity.setDescription(description);
        activity.setReferenceId(referenceId);
        return repository.save(activity);
    }
}

package com.studentos.interview.dto;

import java.util.List;

public record InterviewRecommendationDTO(
        String type,
        String title,
        String description,
        List<Action> actions) {

    /**
     * Safe enumerated actions only - the frontend maps these to its own
     * links. Never arbitrary AI-generated URLs.
     */
    public enum Action {
        PRACTICE_DSA, OPEN_ROADMAP, OPEN_CODING, ASK_AI_MENTOR, START_INTERVIEW
    }
}

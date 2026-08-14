package com.studentos.placement.dto;

import java.util.List;

/**
 * Deterministic placement recommendation (US-PLACE-13). The weakest
 * readiness components drive the recommended action. Actions are a fixed
 * enum the frontend maps to its own routes - the AI cannot inject URLs.
 */
public record PlacementRecommendationDTO(
        String focus,
        String title,
        String description,
        List<Action> actions) {

    public enum Action {
        IMPROVE_RESUME, PRACTICE_CODING, START_INTERVIEW, OPEN_ROADMAP,
        ASK_AI_MENTOR, VIEW_COMPANIES
    }
}

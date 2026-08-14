package com.studentos.ai.dto;

import java.util.List;

public record StudyPlanResponse(
        int availableMinutes,
        int totalMinutes,
        List<Task> tasks) {

    public record Task(String title, int durationMinutes, String reason) {
    }
}

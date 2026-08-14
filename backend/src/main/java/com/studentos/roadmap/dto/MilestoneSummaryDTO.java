package com.studentos.roadmap.dto;

public record MilestoneSummaryDTO(
        Long id,
        String title,
        String status,
        int sequence,
        String category,
        String difficulty,
        int estimatedHours,
        int progressPercentage,
        boolean completed,
        Long topicId) {

    public static MilestoneSummaryDTO from(com.studentos.roadmap.RoadmapMilestone m) {
        return new MilestoneSummaryDTO(
                m.getId(),
                m.getTitle(),
                m.getStatus().name(),
                m.getSequence(),
                m.getCategory() == null ? null : m.getCategory().name(),
                m.getDifficulty() == null ? null : m.getDifficulty().name(),
                m.getEstimatedHours(),
                m.getProgressPercentage(),
                m.getStatus() == com.studentos.roadmap.RoadmapMilestone.Status.COMPLETED,
                m.getTopicId());
    }
}

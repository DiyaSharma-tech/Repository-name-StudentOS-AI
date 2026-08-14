package com.studentos.roadmap.dto;

public record ResourceDTO(
        Long id,
        String title,
        String type,
        String url,
        String description,
        Long topicId) {

    public static ResourceDTO from(com.studentos.roadmap.RoadmapResource r) {
        return new ResourceDTO(r.getId(), r.getTitle(),
                r.getType() == null ? null : r.getType().name(),
                r.getUrl(), r.getDescription(), r.getTopicId());
    }
}

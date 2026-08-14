package com.studentos.classroom.dto;

public record ResourceDTO(
        Long id,
        String title,
        String type,
        String url,
        String description) {
}

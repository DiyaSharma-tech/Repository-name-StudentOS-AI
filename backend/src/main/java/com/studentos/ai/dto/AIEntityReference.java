package com.studentos.ai.dto;

public record AIEntityReference(
        String type,
        Long id,
        String title,
        String url,
        String subtitle
) {}

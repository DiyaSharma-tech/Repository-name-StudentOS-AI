package com.studentos.ai.dto;

import java.time.LocalDateTime;

public record AIMessageDTO(
        Long id,
        String role,
        String content,
        LocalDateTime createdAt) {
}

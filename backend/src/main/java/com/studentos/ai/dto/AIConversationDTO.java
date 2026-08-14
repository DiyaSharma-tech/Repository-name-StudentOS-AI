package com.studentos.ai.dto;

import java.time.LocalDateTime;

public record AIConversationDTO(
        Long id,
        String title,
        String contextType,
        String lastMessagePreview,
        LocalDateTime updatedAt) {
}

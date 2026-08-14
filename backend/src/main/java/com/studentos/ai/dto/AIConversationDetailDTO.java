package com.studentos.ai.dto;

import java.util.List;

public record AIConversationDetailDTO(
        Long id,
        String title,
        String contextType,
        List<AIMessageDTO> messages) {
}

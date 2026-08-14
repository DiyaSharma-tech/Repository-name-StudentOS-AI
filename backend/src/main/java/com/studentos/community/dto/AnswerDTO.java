package com.studentos.community.dto;

import com.studentos.community.entity.PostAnswer;

import java.time.LocalDateTime;

public record AnswerDTO(
        Long id,
        Long postId,
        Long userId,
        String authorName,
        String authorHeadline,
        String content,
        boolean isAccepted,
        boolean isAuthor,
        PostAnswer.Status status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

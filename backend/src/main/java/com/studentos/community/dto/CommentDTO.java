package com.studentos.community.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CommentDTO(
        Long id,
        Long postId,
        Long userId,
        String authorName,
        String authorHeadline,
        String content,
        Long parentCommentId,
        long repliesCount,
        List<CommentDTO> replies,
        boolean isAuthor,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}

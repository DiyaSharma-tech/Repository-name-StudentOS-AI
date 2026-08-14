package com.studentos.community.dto;

import com.studentos.community.entity.CommunityPost;

import java.time.LocalDateTime;

public record PostDTO(
        Long id,
        Long communityId,
        String communityName,
        Long userId,
        String authorName,
        String authorHeadline,
        String title,
        String content,
        CommunityPost.PostType postType,
        CommunityPost.Visibility visibility,
        long likeCount,
        long commentCount,
        long answerCount,
        boolean hasAcceptedAnswer,
        int viewCount,
        boolean isLiked,
        boolean isSaved,
        boolean isPinned,
        boolean isAuthor,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime editedAt
) {}

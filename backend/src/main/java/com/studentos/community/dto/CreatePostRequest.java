package com.studentos.community.dto;

import com.studentos.community.entity.CommunityPost;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @Size(max = 255, message = "Title cannot exceed 255 characters")
        String title,

        @NotBlank(message = "Post content cannot be blank")
        @Size(max = 10000, message = "Content cannot exceed 10000 characters")
        String content,

        CommunityPost.PostType postType,
        CommunityPost.Visibility visibility,
        Long communityId,
        Long sharedPostId
) {}

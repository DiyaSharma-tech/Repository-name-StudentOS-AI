package com.studentos.community.dto;

import java.util.List;

public record UserActivityDTO(
        long myPostsCount,
        long myCommentsCount,
        long myAnswersCount,
        long savedPostsCount,
        long joinedCommunitiesCount,
        List<PostDTO> recentPosts,
        List<AnswerDTO> recentAnswers,
        List<PostDTO> recentSavedPosts
) {}

package com.studentos.community.dto;

import com.studentos.community.entity.Community;
import com.studentos.community.entity.CommunityMember;

import java.time.LocalDateTime;

public record CommunityDTO(
        Long id,
        String name,
        String description,
        Community.Category category,
        Community.Visibility visibility,
        Community.Status status,
        long memberCount,
        long postCount,
        String rules,
        boolean isMember,
        CommunityMember.Role userRole,
        LocalDateTime createdAt
) {}

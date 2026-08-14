package com.studentos.community.dto;

import com.studentos.community.entity.CommunityMember;

import java.time.LocalDateTime;

public record CommunityMemberDTO(
        Long id,
        Long communityId,
        Long userId,
        String userName,
        String userHeadline,
        CommunityMember.Role role,
        CommunityMember.Status status,
        LocalDateTime joinedAt
) {}

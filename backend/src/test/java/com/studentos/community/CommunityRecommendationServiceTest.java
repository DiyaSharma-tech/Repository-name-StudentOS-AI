package com.studentos.community;

import com.studentos.community.dto.CommunityRecommendationDTO;
import com.studentos.community.entity.Community;
import com.studentos.community.entity.CommunityMember;
import com.studentos.community.repository.CommunityMemberRepository;
import com.studentos.community.repository.CommunityPostRepository;
import com.studentos.community.repository.CommunityRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.ResumeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CommunityRecommendationServiceTest {

    @Mock private CommunityRepository communityRepository;
    @Mock private CommunityMemberRepository memberRepository;
    @Mock private CommunityPostRepository postRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;

    private CommunityRecommendationService recommendationService;

    @BeforeEach
    void setup() {
        recommendationService = new CommunityRecommendationService(
                communityRepository, memberRepository, postRepository,
                profileRepository, resumeRepository
        );
    }

    @Test
    void recommendsRelevantCommunitiesMatchingStudentProfile() {
        Long userId = 5L;

        StudentProfile profile = new StudentProfile();
        profile.setCareerGoal("AI Engineer");
        profile.setSkills(List.of("Python", "TensorFlow", "Machine Learning"));
        profile.setInterests(List.of("Deep Learning"));

        Community c1 = new Community();
        c1.setName("Artificial Intelligence Pioneers");
        c1.setDescription("Deep learning, Python, and neural networks discussions.");
        c1.setCategory(Community.Category.AI);
        c1.setStatus(Community.Status.ACTIVE);

        Community c2 = new Community();
        c2.setName("Culinary Arts Group");
        c2.setDescription("Cooking and baking recipes.");
        c2.setCategory(Community.Category.GENERAL);
        c2.setStatus(Community.Status.ACTIVE);

        when(communityRepository.findAll()).thenReturn(List.of(c1, c2));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId)).thenReturn(List.of());
        when(memberRepository.findByUserIdAndStatus(userId, CommunityMember.Status.ACTIVE)).thenReturn(List.of());

        List<CommunityRecommendationDTO> result = recommendationService.recommend(userId, 10);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("Artificial Intelligence Pioneers", result.get(0).community().name());
        assertTrue(result.get(0).relevanceScore() >= 80);
        assertTrue(result.get(0).matchingSkills().contains("python") || result.get(0).matchingSkills().contains("machine learning"));
        verify(memberRepository).countMembersByCommunity(CommunityMember.Status.ACTIVE);
        verify(postRepository).countVisiblePostsByCommunity();
    }
}

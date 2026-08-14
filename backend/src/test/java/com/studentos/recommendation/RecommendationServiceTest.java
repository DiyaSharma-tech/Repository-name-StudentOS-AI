package com.studentos.recommendation;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.community.CommunityRecommendationService;
import com.studentos.news.NewsRecommendationService;
import com.studentos.opportunity.OpportunitySearchService;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock private StudentContextService studentContextService;
    @Mock private SkillGapEngine skillGapEngine;
    @Mock private OpportunitySearchService opportunitySearchService;
    @Mock private OpportunityApplicationRepository applicationRepository;
    @Mock private NewsRecommendationService newsRecommendationService;
    @Mock private CommunityRecommendationService communityRecommendationService;
    @Mock private RecommendationRepository recommendationRepository;
    @Mock private RecommendationFeedbackRepository feedbackRepository;
    @Mock private UserRepository userRepository;

    private RecommendationService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationService(
                studentContextService, skillGapEngine, opportunitySearchService,
                applicationRepository, newsRecommendationService,
                communityRecommendationService, recommendationRepository, feedbackRepository,
                userRepository
        );
    }

    @Test
    void testGetUnifiedRecommendations() {
        RecommendationDtos.StudentProfileContext context = new RecommendationDtos.StudentProfileContext(
                1L, "Rishi", "Backend Developer", "Backend Engineer", "Google",
                Set.of("Java", "Spring Boot"), Set.of("Cloud"), 1, 85, 10, 2, 1, 1, 2, 3
        );
        when(studentContextService.buildContext(1L)).thenReturn(context);
        when(opportunitySearchService.search(eq(1L), any())).thenReturn(new PageImpl<>(Collections.emptyList()));
        when(newsRecommendationService.recommend(eq(1L), anyInt())).thenReturn(Collections.emptyList());
        when(communityRecommendationService.recommend(eq(1L), anyInt())).thenReturn(Collections.emptyList());
        when(skillGapEngine.analyzeGaps(any(), anyString())).thenReturn(List.of(
                new RecommendationDtos.SkillGapView("Docker", "None", "Intermediate", "HIGH", "Needed", "Practice containerization")
        ));

        RecommendationDtos.UnifiedRecommendationResponse resp = service.getUnifiedRecommendations(1L);
        assertNotNull(resp);
        assertEquals("Rishi", resp.studentContext().name());
        assertEquals("Backend Developer", resp.studentContext().targetRole());
        assertEquals(1, resp.skillGaps().size());
        assertEquals("Docker", resp.skillGaps().get(0).skillName());
    }

    @Test
    void testRecordFeedbackSuccess() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        Recommendation rec = new Recommendation();
        rec.setId(10L);
        rec.setUser(user);
        when(recommendationRepository.findById(10L)).thenReturn(Optional.of(rec));
        when(feedbackRepository.findByRecommendationIdAndUserId(10L, 1L)).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> service.recordFeedback(1L, 10L, "HELPFUL", "Great match!"));
        verify(feedbackRepository, times(1)).save(any(RecommendationFeedback.class));
    }

    @Test
    void testDismissRecommendation() {
        User user = new User();
        user.setId(1L);
        Recommendation rec = new Recommendation();
        rec.setId(20L);
        rec.setUser(user);
        rec.setStatus(Recommendation.Status.NEW);
        when(recommendationRepository.findById(20L)).thenReturn(Optional.of(rec));

        service.dismissRecommendation(1L, 20L);
        assertEquals(Recommendation.Status.DISMISSED, rec.getStatus());
        verify(recommendationRepository, times(1)).save(rec);
    }
}

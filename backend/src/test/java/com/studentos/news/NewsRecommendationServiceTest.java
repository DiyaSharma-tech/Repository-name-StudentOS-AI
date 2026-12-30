package com.studentos.news;

import com.studentos.news.dto.RecommendedNewsDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class NewsRecommendationServiceTest {

    @Mock private NewsArticleRepository articleRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private SavedNewsRepository savedNewsRepository;
    @Mock private NewsReadHistoryRepository readHistoryRepository;

    private NewsRecommendationService recommendationService;

    @BeforeEach
    void setup() {
        recommendationService = new NewsRecommendationService(
                articleRepository, profileRepository, resumeRepository,
                savedNewsRepository, readHistoryRepository
        );
    }


    @Test
    void anonymousRecommendationsSkipPersonalizationAndUserStateQueries() {
        NewsArticle article = new NewsArticle();
        article.setId(7L);
        article.setTitle("AI engineering update");
        article.setCategory(NewsCategory.AI_ML);
        article.setPublishedAt(LocalDateTime.now());
        article.setStatus(NewsArticle.Status.ACTIVE);
        when(articleRepository.findTop100ByStatusOrderByPublishedAtDesc(NewsArticle.Status.ACTIVE))
                .thenReturn(List.of(article));

        List<RecommendedNewsDTO> recommendations = recommendationService.recommend(null, 5);

        assertEquals(1, recommendations.size());
        assertFalse(recommendations.get(0).article().savedStatus());
        assertFalse(recommendations.get(0).article().readStatus());
        verify(profileRepository, never()).findByUserId(null);
        verify(resumeRepository, never()).findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(null);
        verify(savedNewsRepository, never()).findByUserIdAndNewsArticleIdIn(eq(null), anyList());
        verify(readHistoryRepository, never()).findByUserIdAndNewsArticleIdIn(eq(null), anyList());
    }

    @Test
    void recommendsArticlesMatchingStudentCareerGoalAndSkills() {
        Long userId = 42L;

        StudentProfile profile = new StudentProfile();
        profile.setCareerGoal("Backend Developer");
        profile.setSkills(List.of("Java", "Spring Boot", "MySQL", "Docker"));
        profile.setInterests(List.of("Cloud", "Microservices"));
        profile.setDreamCompany("Google");

        NewsArticle a1 = new NewsArticle();
        a1.setId(1L);
        a1.setTitle("Spring Boot 4.0 and Modern Java Backend Engineering");
        a1.setDescription("Enterprise guide to Docker, Spring Boot, and cloud microservices.");
        a1.setCategory(NewsCategory.SOFTWARE_DEVELOPMENT);
        a1.setSourceName("GitHub Blog");
        a1.setUrl("https://github.blog/spring");
        a1.setPublishedAt(LocalDateTime.now());
        a1.setStatus(NewsArticle.Status.ACTIVE);

        NewsArticle a2 = new NewsArticle();
        a2.setId(2L);
        a2.setTitle("New Fashion Startup Raises Seed Funding");
        a2.setDescription("E-commerce retail trends in apparel.");
        a2.setCategory(NewsCategory.STARTUPS);
        a2.setSourceName("Retail News");
        a2.setUrl("https://retail.com/seed");
        a2.setPublishedAt(LocalDateTime.now().minusDays(3));
        a2.setStatus(NewsArticle.Status.ACTIVE);

        when(articleRepository.findTop100ByStatusOrderByPublishedAtDesc(NewsArticle.Status.ACTIVE))
                .thenReturn(List.of(a1, a2));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(resumeRepository.findByUserIdAndIsActiveTrueOrderByUpdatedAtDesc(userId)).thenReturn(List.of());
        when(savedNewsRepository.findByUserIdAndNewsArticleIdIn(eq(userId), anyList())).thenReturn(List.of());
        when(readHistoryRepository.findByUserIdAndNewsArticleIdIn(eq(userId), anyList())).thenReturn(List.of());

        List<RecommendedNewsDTO> recs = recommendationService.recommend(userId, 10);

        assertNotNull(recs);
        assertEquals(2, recs.size());

        // Spring Boot article should rank first with high relevance score
        RecommendedNewsDTO top = recs.get(0);
        assertEquals(1L, top.article().id());
        assertTrue(top.relevanceScore() >= 80);
        assertTrue(top.reason().toLowerCase().contains("backend") || top.reason().toLowerCase().contains("skills"));
        assertTrue(top.matchingSkills().contains("java") || top.matchingSkills().contains("spring boot"));
        verify(savedNewsRepository).findByUserIdAndNewsArticleIdIn(eq(userId), anyList());
        verify(readHistoryRepository).findByUserIdAndNewsArticleIdIn(eq(userId), anyList());
    }
}

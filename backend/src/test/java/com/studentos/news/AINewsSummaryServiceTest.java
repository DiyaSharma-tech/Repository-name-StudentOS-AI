package com.studentos.news;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.ai.provider.AIProvider;
import com.studentos.news.dto.AINewsSummaryDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AINewsSummaryServiceTest {

    @Mock private AIProvider aiProvider;
    @Mock private NewsArticleRepository articleRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private NewsRateLimiter rateLimiter;

    private AINewsSummaryService summaryService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setup() {
        objectMapper = new ObjectMapper();
        summaryService = new AINewsSummaryService(
                aiProvider, articleRepository, profileRepository, rateLimiter, objectMapper
        );
    }

    @Test
    void generatesStructuredAISummaryWhenProviderAvailable() {
        Long articleId = 1L;
        NewsArticle article = new NewsArticle();
        article.setId(articleId);
        article.setTitle("Quantum Computing Cloud APIs Launched");
        article.setDescription("Major cloud provider launches quantum compute simulators.");
        article.setUrl("https://cloud.com/quantum");
        article.setSourceName("Cloud Provider");
        article.setCategory(NewsCategory.CLOUD_DEVOPS);
        article.setPublishedAt(LocalDateTime.now());

        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(profileRepository.findByUserId(any())).thenReturn(Optional.empty());

        String mockAIJson = """
                {
                  "keyPoint": "Quantum compute simulation APIs are now broadly accessible to developers via cloud SDKs.",
                  "whyItMatters": "Lowers barriers to testing quantum algorithms.",
                  "careerImpact": "Prepares engineers for emerging specialized cloud roles.",
                  "importantTechnologies": ["Quantum SDK", "Python", "Cloud APIs"],
                  "potentialImpact": "Accelerates materials science and cryptography research."
                }
                """;

        when(aiProvider.generate(anyString(), anyString())).thenReturn(mockAIJson);

        AINewsSummaryDTO summary = summaryService.summarize(10L, articleId);

        assertNotNull(summary);
        assertEquals("AI_GENERATED", summary.mode());
        assertEquals("Quantum compute simulation APIs are now broadly accessible to developers via cloud SDKs.", summary.keyPoint());
        assertTrue(summary.importantTechnologies().contains("Python"));
    }

    @Test
    void fallsBackGracefullyWhenAIProviderFails() {
        Long articleId = 1L;
        NewsArticle article = new NewsArticle();
        article.setId(articleId);
        article.setTitle("Docker and Kubernetes Container Security Guide");
        article.setDescription("Best practices for securing containerized microservices.");
        article.setUrl("https://docker.com/security");
        article.setSourceName("DevSecOps");
        article.setCategory(NewsCategory.CYBERSECURITY);
        article.setPublishedAt(LocalDateTime.now());

        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(profileRepository.findByUserId(any())).thenReturn(Optional.empty());
        when(aiProvider.generate(anyString(), anyString())).thenThrow(new RuntimeException("API connection timeout"));

        AINewsSummaryDTO summary = summaryService.summarize(10L, articleId);

        assertNotNull(summary);
        assertEquals("DETERMINISTIC_FALLBACK", summary.mode());
        assertNotNull(summary.keyPoint());
        assertTrue(summary.importantTechnologies().contains("Docker") || summary.importantTechnologies().contains("Kubernetes"));
    }

    @Test
    void rejectsSummaryForRemovedArticle() {
        NewsArticle article = new NewsArticle();
        article.setId(2L);
        article.setStatus(NewsArticle.Status.REMOVED);
        when(articleRepository.findById(2L)).thenReturn(Optional.of(article));

        org.junit.jupiter.api.Assertions.assertThrows(
                com.studentos.common.ResourceNotFoundException.class,
                () -> summaryService.summarize(10L, 2L)
        );
        org.mockito.Mockito.verifyNoInteractions(aiProvider);
    }

    @Test
    void rejectsSummaryForArchivedArticle() {
        NewsArticle article = new NewsArticle();
        article.setId(3L);
        article.setStatus(NewsArticle.Status.ARCHIVED);
        when(articleRepository.findById(3L)).thenReturn(Optional.of(article));

        org.junit.jupiter.api.Assertions.assertThrows(
                com.studentos.common.ResourceNotFoundException.class,
                () -> summaryService.summarize(10L, 3L)
        );
        org.mockito.Mockito.verifyNoInteractions(aiProvider);
    }
}

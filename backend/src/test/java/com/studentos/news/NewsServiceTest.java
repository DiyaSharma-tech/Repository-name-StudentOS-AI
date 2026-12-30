package com.studentos.news;

import com.studentos.admin.AuditLogService;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import com.studentos.news.dto.AdminNewsRequest;
import com.studentos.news.dto.NewsDetailDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.entity.SavedNews;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.NewsSourceRepository;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.opportunity.OpportunityMatchService;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.security.UserPrincipal;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsServiceTest {

    @Mock private NewsArticleRepository articleRepository;
    @Mock private NewsSourceRepository sourceRepository;
    @Mock private SavedNewsRepository savedNewsRepository;
    @Mock private NewsReadHistoryRepository readHistoryRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private OpportunityRepository opportunityRepository;
    @Mock private OpportunityMatchService opportunityMatchService;
    @Mock private com.studentos.placement.repository.CompanyRepository companyRepository;
    @Mock private NewsRecommendationService recommendationService;
    @Mock private NewsUrlValidator urlValidator;
    @Mock private NewsRateLimiter rateLimiter;
    @Mock private AuditLogService auditLogService;

    private NewsService newsService;

    @BeforeEach
    void setup() {
        newsService = new NewsService(
                articleRepository, sourceRepository, savedNewsRepository,
                readHistoryRepository, profileRepository, opportunityRepository,
                opportunityMatchService, companyRepository, recommendationService,
                urlValidator, rateLimiter, auditLogService
        );
    }

    @Test
    void getArticleDetailIncrementsViewCountAndReturnsEnrichedDTO() {
        Long userId = 10L;
        Long articleId = 100L;

        NewsArticle article = new NewsArticle();
        article.setId(articleId);
        article.setTitle("AI in Software Engineering");
        article.setDescription("New breakthrough in automated coding");
        article.setUrl("https://techcrunch.com/article");
        article.setSourceName("TechCrunch");
        article.setCategory(NewsCategory.AI_ML);
        article.setPublishedAt(LocalDateTime.now());
        article.setStatus(NewsArticle.Status.ACTIVE);
        article.setViewCount(5);

        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(savedNewsRepository.existsByUserIdAndNewsArticleId(userId, articleId)).thenReturn(true);
        when(readHistoryRepository.existsByUserIdAndNewsArticleId(userId, articleId)).thenReturn(false);
        when(recommendationService.calculateRelevance(any(), any(), any(), any(), any()))
                .thenReturn(new NewsRecommendationService.RelevanceResult(85, "Matches your AI career focus", List.of("AI")));
        when(opportunityRepository.findByStatus(any())).thenReturn(List.of());

        NewsDetailDTO dto = newsService.getArticleDetail(userId, articleId);

        assertNotNull(dto);
        assertEquals("AI in Software Engineering", dto.title());
        assertTrue(dto.savedStatus());
        assertFalse(dto.readStatus());
        assertEquals(85, dto.relevanceScore());
        assertEquals(6, article.getViewCount()); // Incremented
        verify(articleRepository).save(article);
    }

    @Test
    void throwsNotFoundForRemovedArticle() {
        NewsArticle article = new NewsArticle();
        article.setId(100L);
        article.setStatus(NewsArticle.Status.REMOVED);

        when(articleRepository.findById(100L)).thenReturn(Optional.of(article));

        assertThrows(ResourceNotFoundException.class, () -> newsService.getArticleDetail(10L, 100L));
    }

    @Test
    void saveAndUnsaveArticle() {
        Long userId = 10L;
        Long articleId = 100L;

        NewsArticle article = new NewsArticle();
        article.setId(articleId);
        article.setSaveCount(2);

        when(articleRepository.findById(articleId)).thenReturn(Optional.of(article));
        when(savedNewsRepository.existsByUserIdAndNewsArticleId(userId, articleId))
                .thenReturn(false) // first save
                .thenReturn(true);  // then unsave

        boolean saved = newsService.saveArticle(userId, articleId);
        assertTrue(saved);
        assertEquals(3, article.getSaveCount());
        verify(savedNewsRepository).save(any(SavedNews.class));

        boolean unsaved = newsService.unsaveArticle(userId, articleId);
        assertTrue(unsaved);
        assertEquals(2, article.getSaveCount());
        verify(savedNewsRepository).deleteByUserIdAndNewsArticleId(userId, articleId);
    }

    @Test
    void adminArticleCreationAndAuditLogging() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        AdminNewsRequest req = new AdminNewsRequest(
                "Go 1.25 Released", "New performance enhancements", "Full text", "Summary",
                "https://golang.org/news", "https://golang.org/img.png", "Go Blog",
                "https://golang.org", "Go Team", NewsCategory.SOFTWARE_DEVELOPMENT,
                LocalDateTime.now(), NewsArticle.Status.ACTIVE
        );

        when(urlValidator.requireSafe(anyString())).thenReturn("https://golang.org/news");

        NewsArticle saved = new NewsArticle();
        saved.setId(500L);
        saved.setTitle("Go 1.25 Released");
        saved.setUrl("https://golang.org/news");
        saved.setCategory(NewsCategory.SOFTWARE_DEVELOPMENT);
        saved.setPublishedAt(LocalDateTime.now());
        saved.setSourceName("Go Blog");

        when(articleRepository.save(any(NewsArticle.class))).thenReturn(saved);

        var dto = newsService.createArticleByAdmin(admin, req);

        assertNotNull(dto);
        assertEquals("Go 1.25 Released", dto.title());
        verify(auditLogService).record(eq(admin), eq("NEWS_ARTICLE_CREATED"), eq("NEWS_ARTICLE"), eq(500L), anyString());
    }
    @Test
    void adminArticleCreationRejectsUnsafeImageUrlBeforeSaving() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        AdminNewsRequest req = new AdminNewsRequest(
                "Unsafe image", "Description", "Content", "Summary",
                "https://news.example.com/article", "javascript:alert(1)", "Example News",
                "https://news.example.com", "Editor", NewsCategory.TECHNOLOGY,
                LocalDateTime.now(), NewsArticle.Status.ACTIVE
        );

        when(urlValidator.requireSafe("https://news.example.com/article"))
                .thenReturn("https://news.example.com/article");
        when(urlValidator.requireSafe("javascript:alert(1)"))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL scheme"));

        assertThrows(ApiException.class, () -> newsService.createArticleByAdmin(admin, req));
        org.mockito.Mockito.verify(articleRepository, org.mockito.Mockito.never()).save(any(NewsArticle.class));
    }

    @Test
    void adminArticleCreationValidatesSourceUrlBeforeSaving() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        AdminNewsRequest req = new AdminNewsRequest(
                "Unsafe source", "Description", "Content", "Summary",
                "https://news.example.com/article", "https://news.example.com/image.png", "Example News",
                "file:///etc/passwd", "Editor", NewsCategory.TECHNOLOGY,
                LocalDateTime.now(), NewsArticle.Status.ACTIVE
        );

        when(urlValidator.requireSafe("https://news.example.com/article"))
                .thenReturn("https://news.example.com/article");
        when(urlValidator.requireSafe("https://news.example.com/image.png"))
                .thenReturn("https://news.example.com/image.png");
        when(urlValidator.requireSafe("file:///etc/passwd"))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL scheme"));

        assertThrows(ApiException.class, () -> newsService.createArticleByAdmin(admin, req));
        org.mockito.Mockito.verify(articleRepository, org.mockito.Mockito.never()).save(any(NewsArticle.class));
    }

}

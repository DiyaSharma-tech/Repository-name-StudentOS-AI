package com.studentos.news;

import com.studentos.common.ApiResponse;
import com.studentos.news.controller.NewsController;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.NewsDetailDTO;
import com.studentos.news.dto.RecommendedNewsDTO;
import com.studentos.news.dto.TrendingNewsDTO;
import com.studentos.news.entity.NewsCategory;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsControllerTest {

    @Mock private NewsService newsService;
    @Mock private NewsSearchService searchService;
    @Mock private NewsRecommendationService recommendationService;
    @Mock private NewsTrendingService trendingService;
    @Mock private AINewsSummaryService aiSummaryService;

    private NewsController controller;

    @BeforeEach
    void setup() {
        controller = new NewsController(
                newsService, searchService, recommendationService, trendingService, aiSummaryService
        );
    }

    @Test
    void listNewsReturnsPagedArticles() {
        UserPrincipal principal = new UserPrincipal(10L, "student@test.com", "ROLE_STUDENT", "STUDENT");
        NewsArticleDTO dto = new NewsArticleDTO(
                1L, "React 19 Announced", "Summary", "Full", "https://react.dev", null,
                "React Team", "https://react.dev", "Team", NewsCategory.SOFTWARE_DEVELOPMENT,
                LocalDateTime.now(), false, false, 10, 2, 1
        );
        Page<NewsArticleDTO> page = new PageImpl<>(List.of(dto));

        when(searchService.searchNews(eq(10L), any(), any(), any(), any(), any(), any(), any(), eq("latest"), eq(0), eq(20)))
                .thenReturn(page);

        ApiResponse<Page<NewsArticleDTO>> res = controller.listNews(principal, null, null, null, null, null, null, null, "latest", 0, 20);

        assertNotNull(res);
        assertTrue(res.success());
        assertEquals(1, res.data().getContent().size());
        assertEquals("React 19 Announced", res.data().getContent().get(0).title());
    }

    @Test
    void getArticleDetail() {
        UserPrincipal principal = new UserPrincipal(10L, "student@test.com", "ROLE_STUDENT", "STUDENT");
        NewsDetailDTO dto = new NewsDetailDTO(
                1L, "React 19 Announced", "Summary", "Full", "Summary text", "https://react.dev", null,
                "React Team", "https://react.dev", "Team", NewsCategory.SOFTWARE_DEVELOPMENT,
                LocalDateTime.now(), false, true, 10, 2, 1, 90, "Great for frontend careers",
                List.of("React", "JavaScript"), List.of()
        );

        when(newsService.getArticleDetail(10L, 1L)).thenReturn(dto);

        ApiResponse<NewsDetailDTO> res = controller.getArticle(principal, 1L);

        assertNotNull(res);
        assertEquals(90, res.data().relevanceScore());
        verify(newsService).getArticleDetail(10L, 1L);
    }

    @Test
    void saveAndUnsaveArticle() {
        UserPrincipal principal = new UserPrincipal(10L, "student@test.com", "ROLE_STUDENT", "STUDENT");

        ApiResponse<Void> saveRes = controller.saveArticle(principal, 1L);
        assertNotNull(saveRes);
        assertTrue(saveRes.success());
        verify(newsService).saveArticle(10L, 1L);

        ApiResponse<Void> unsaveRes = controller.unsaveArticle(principal, 1L);
        assertNotNull(unsaveRes);
        assertTrue(unsaveRes.success());
        verify(newsService).unsaveArticle(10L, 1L);
    }
}

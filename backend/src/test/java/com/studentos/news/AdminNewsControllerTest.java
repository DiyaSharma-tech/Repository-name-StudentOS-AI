package com.studentos.news;

import com.studentos.common.ApiResponse;
import com.studentos.news.controller.AdminNewsController;
import com.studentos.news.dto.AdminNewsRequest;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.NewsSourceDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.entity.NewsSource;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminNewsControllerTest {

    @Mock private NewsService newsService;
    @Mock private NewsSearchService searchService;

    private AdminNewsController controller;

    @BeforeEach
    void setup() {
        controller = new AdminNewsController(newsService, searchService);
    }

    @Test
    void createNewsArticle() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        AdminNewsRequest req = new AdminNewsRequest(
                "Editorial Notice", "Description", "Content", "Summary",
                "https://studentos.ai/news", null, "Editorial", "https://studentos.ai",
                "Admin", NewsCategory.CAREER, LocalDateTime.now(), NewsArticle.Status.ACTIVE
        );

        NewsArticleDTO dto = new NewsArticleDTO(
                99L, "Editorial Notice", "Description", "Summary", "https://studentos.ai/news",
                null, "Editorial", "https://studentos.ai", "Admin", NewsCategory.CAREER,
                LocalDateTime.now(), false, false, 0, 0, 0
        );

        when(newsService.createArticleByAdmin(admin, req)).thenReturn(dto);

        ApiResponse<NewsArticleDTO> res = controller.createNews(admin, req);

        assertNotNull(res);
        assertTrue(res.success());
        assertEquals("Editorial Notice", res.data().title());
        verify(newsService).createArticleByAdmin(admin, req);
    }

    @Test
    void archiveAndRemoveArticle() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        NewsArticleDTO archived = new NewsArticleDTO(
                99L, "Editorial Notice", "Description", "Summary", "https://studentos.ai/news",
                null, "Editorial", "https://studentos.ai", "Admin", NewsCategory.CAREER,
                LocalDateTime.now(), false, false, 0, 0, 0
        );

        when(newsService.archiveArticleByAdmin(admin, 99L)).thenReturn(archived);

        ApiResponse<NewsArticleDTO> res = controller.archiveNews(admin, 99L);
        assertNotNull(res);
        verify(newsService).archiveArticleByAdmin(admin, 99L);
    }

    @Test
    void toggleSource() {
        UserPrincipal admin = new UserPrincipal(1L, "admin@test.com", "ROLE_ADMIN", "ADMIN");
        NewsSourceDTO src = new NewsSourceDTO(1L, "Tech Feed", "https://tech.feed", NewsSource.SourceType.RSS, false, LocalDateTime.now(), LocalDateTime.now());

        when(newsService.toggleSource(admin, 1L, false)).thenReturn(src);

        ApiResponse<NewsSourceDTO> res = controller.toggleSource(admin, 1L, false);
        assertNotNull(res);
        assertEquals(false, res.data().active());
        verify(newsService).toggleSource(admin, 1L, false);
    }
}

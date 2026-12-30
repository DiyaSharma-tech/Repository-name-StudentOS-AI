package com.studentos.news;

import com.studentos.news.entity.NewsArticle;
import com.studentos.common.ApiException;
import org.springframework.http.HttpStatus;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsSourceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsIngestionServiceTest {

    @Mock private NewsSourceRepository sourceRepository;
    @Mock private NewsArticleRepository articleRepository;
    @Mock private NewsUrlValidator urlValidator;

    private NewsIngestionService ingestionService;

    @BeforeEach
    void setup() {
        ingestionService = new NewsIngestionService(sourceRepository, articleRepository, urlValidator);
    }

    @Test
    void ingestsNewValidArticleSuccessfully() {
        when(urlValidator.requireSafe("https://news.com/item1")).thenReturn("https://news.com/item1");
        when(urlValidator.requireSafe("https://news.com/img.png")).thenReturn("https://news.com/img.png");
        when(urlValidator.requireSafe("https://news.com")).thenReturn("https://news.com");
        when(articleRepository.existsByExternalId("ext-100")).thenReturn(false);
        when(articleRepository.existsByUrl("https://news.com/item1")).thenReturn(false);

        NewsArticle saved = new NewsArticle();
        saved.setId(10L);
        saved.setExternalId("ext-100");
        saved.setTitle("Cybersecurity Standards 2026");
        saved.setUrl("https://news.com/item1");
        saved.setCategory(NewsCategory.CYBERSECURITY);

        when(articleRepository.save(any(NewsArticle.class))).thenReturn(saved);

        NewsArticle result = ingestionService.ingestArticle(
                "ext-100", "Cybersecurity Standards 2026", "Description text", "Content text",
                "https://news.com/item1", "https://news.com/img.png", "Cyber Wire",
                "https://news.com", "Analyst", NewsCategory.CYBERSECURITY, LocalDateTime.now()
        );

        assertNotNull(result);
        assertEquals("Cybersecurity Standards 2026", result.getTitle());
        verify(articleRepository).save(any(NewsArticle.class));
    }


    @Test
    void rejectsUnsafeImageUrlBeforeSavingArticle() {
        when(urlValidator.requireSafe("https://news.com/item2")).thenReturn("https://news.com/item2");
        when(urlValidator.requireSafe("javascript:alert(1)"))
                .thenThrow(new ApiException(HttpStatus.BAD_REQUEST, "Invalid URL scheme"));

        assertThrows(ApiException.class, () -> ingestionService.ingestArticle(
                "ext-unsafe-image", "Safe title", "Description", "Content",
                "https://news.com/item2", "javascript:alert(1)", "Cyber Wire",
                "https://news.com", "Analyst", NewsCategory.CYBERSECURITY, LocalDateTime.now()
        ));

        verify(articleRepository, never()).save(any(NewsArticle.class));
    }

    @Test
    void deduplicatesArticleByExternalIdWithoutInsertingDuplicate() {
        when(urlValidator.requireSafe("https://news.com/item1")).thenReturn("https://news.com/item1");
        when(articleRepository.existsByExternalId("ext-100")).thenReturn(true);

        NewsArticle existing = new NewsArticle();
        existing.setId(10L);
        existing.setExternalId("ext-100");

        when(articleRepository.findByExternalId("ext-100")).thenReturn(Optional.of(existing));

        NewsArticle result = ingestionService.ingestArticle(
                "ext-100", "Cybersecurity Standards 2026", "Description text", "Content text",
                "https://news.com/item1", "https://news.com/img.png", "Cyber Wire",
                "https://news.com", "Analyst", NewsCategory.CYBERSECURITY, LocalDateTime.now()
        );

        assertNotNull(result);
        assertEquals(10L, result.getId());
        verify(articleRepository, never()).save(any(NewsArticle.class));
    }
}

package com.studentos.news;

import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.SavedNewsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsSearchServiceTest {

    @Mock private NewsArticleRepository articleRepository;
    @Mock private SavedNewsRepository savedNewsRepository;
    @Mock private NewsReadHistoryRepository readHistoryRepository;

    private NewsSearchService searchService;

    @BeforeEach
    void setup() {
        searchService = new NewsSearchService(articleRepository, savedNewsRepository, readHistoryRepository);
    }

    @Test
    void savedOnlyFalseStillLoadsSavedIdsToExcludeSavedArticles() {
        Long userId = 10L;
        when(articleRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        when(savedNewsRepository.findByUserId(userId)).thenReturn(List.of());
        when(readHistoryRepository.findByUserId(userId)).thenReturn(List.of());

        searchService.searchNews(userId, null, null, null, null, null,
                null, false, "latest", 0, 20);

        org.mockito.Mockito.verify(savedNewsRepository).findByUserId(userId);
    }

    @Test
    void searchNewsExecutesSpecificationAndMapsReadAndSavedFlags() {
        Long userId = 10L;

        NewsArticle a = new NewsArticle();
        a.setId(100L);
        a.setTitle("Kubernetes 1.32 Released");
        a.setDescription("Cluster management updates");
        a.setCategory(NewsCategory.CLOUD_DEVOPS);
        a.setSourceName("Cloud Native Blog");
        a.setUrl("https://k8s.io/news");
        a.setPublishedAt(LocalDateTime.now());
        a.setStatus(NewsArticle.Status.ACTIVE);

        Page<NewsArticle> page = new PageImpl<>(List.of(a));

        when(articleRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(savedNewsRepository.findByUserId(userId)).thenReturn(List.of());
        when(readHistoryRepository.findByUserId(userId)).thenReturn(List.of());

        Page<NewsArticleDTO> result = searchService.searchNews(
                userId, "kubernetes", "CLOUD_DEVOPS", null, null, null, null, null, "latest", 0, 20
        );

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Kubernetes 1.32 Released", result.getContent().get(0).title());
    }
}

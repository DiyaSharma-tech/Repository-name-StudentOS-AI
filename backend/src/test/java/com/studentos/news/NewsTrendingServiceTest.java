package com.studentos.news;

import com.studentos.news.dto.TrendingNewsDTO;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NewsTrendingServiceTest {

    @Mock private NewsArticleRepository articleRepository;
    @Mock private SavedNewsRepository savedNewsRepository;
    @Mock private NewsReadHistoryRepository readHistoryRepository;

    private NewsTrendingService trendingService;

    @BeforeEach
    void setup() {
        trendingService = new NewsTrendingService(articleRepository, savedNewsRepository, readHistoryRepository);
    }

    @Test
    void calculatesTrendingScoresWithEngagementAndRecency() {
        NewsArticle highlyActiveRecent = new NewsArticle();
        highlyActiveRecent.setId(1L);
        highlyActiveRecent.setTitle("Major AI Breakthrough");
        highlyActiveRecent.setCategory(NewsCategory.AI_ML);
        highlyActiveRecent.setSourceName("Tech Wire");
        highlyActiveRecent.setUrl("https://techwire.com/ai");
        highlyActiveRecent.setViewCount(250);
        highlyActiveRecent.setSaveCount(40);
        highlyActiveRecent.setShareCount(20);
        highlyActiveRecent.setPublishedAt(LocalDateTime.now().minusHours(2));

        NewsArticle oldArticle = new NewsArticle();
        oldArticle.setId(2L);
        oldArticle.setTitle("Historical Tech Story");
        oldArticle.setCategory(NewsCategory.TECHNOLOGY);
        oldArticle.setSourceName("Archive");
        oldArticle.setUrl("https://archive.com/tech");
        oldArticle.setViewCount(20);
        oldArticle.setSaveCount(1);
        oldArticle.setShareCount(0);
        oldArticle.setPublishedAt(LocalDateTime.now().minusDays(10));

        when(articleRepository.findTrendingArticles(eq(NewsArticle.Status.ACTIVE), any(), any()))
                .thenReturn(List.of(highlyActiveRecent, oldArticle));
        when(savedNewsRepository.findByUserIdAndNewsArticleIdIn(eq(10L), any()))
                .thenReturn(List.of());
        when(readHistoryRepository.findByUserIdAndNewsArticleIdIn(eq(10L), any()))
                .thenReturn(List.of());

        List<TrendingNewsDTO> list = trendingService.getTrending(10L, 5);

        assertNotNull(list);
        assertEquals(2, list.size());
        assertTrue(list.get(0).trendingScore() > list.get(1).trendingScore());
        assertEquals(1L, list.get(0).article().id());
    }
}

package com.studentos.news;

import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.TrendingNewsDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.SavedNewsRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


@Service
public class NewsTrendingService {

    private final NewsArticleRepository articleRepository;
    private final SavedNewsRepository savedNewsRepository;
    private final NewsReadHistoryRepository readHistoryRepository;

    public NewsTrendingService(NewsArticleRepository articleRepository,
                               SavedNewsRepository savedNewsRepository,
                               NewsReadHistoryRepository readHistoryRepository) {
        this.articleRepository = articleRepository;
        this.savedNewsRepository = savedNewsRepository;
        this.readHistoryRepository = readHistoryRepository;
    }

    @Transactional(readOnly = true)
    public List<TrendingNewsDTO> getTrending(Long userId, int limit) {
        int boundedLimit = Math.min(Math.max(1, limit), 50);

        LocalDateTime since = LocalDateTime.now().minusDays(14);
        List<NewsArticle> candidates = articleRepository.findTrendingArticles(
                NewsArticle.Status.ACTIVE, since, PageRequest.of(0, Math.min(100, boundedLimit * 3)));

        if (candidates.isEmpty()) {
            candidates = articleRepository.findTop100ByStatusOrderByPublishedAtDesc(NewsArticle.Status.ACTIVE);
        }

        Set<Long> candidateIds = candidates.stream()
                .map(NewsArticle::getId)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        Set<Long> userSaved = new HashSet<>();
        Set<Long> userRead = new HashSet<>();
        if (userId != null && !candidateIds.isEmpty()) {
            savedNewsRepository.findByUserIdAndNewsArticleIdIn(userId, candidateIds)
                    .forEach(saved -> userSaved.add(saved.getNewsArticleId()));
            readHistoryRepository.findByUserIdAndNewsArticleIdIn(userId, candidateIds)
                    .forEach(read -> userRead.add(read.getNewsArticleId()));
        }

        LocalDateTime now = LocalDateTime.now();
        List<TrendingNewsDTO> list = new ArrayList<>();

        for (NewsArticle a : candidates) {
            double raw = (a.getViewCount() * 1.0) + (a.getSaveCount() * 3.0) + (a.getShareCount() * 2.0) + 5.0;
            long hoursOld = Math.max(0, Duration.between(a.getPublishedAt(), now).toHours());
            double daysOld = hoursOld / 24.0;
            double decay = 1.0 / (1.0 + (0.15 * daysOld));
            double score = Math.round(raw * decay * 100.0) / 100.0;

            NewsArticleDTO dto = NewsSearchService.toDto(a, userRead.contains(a.getId()), userSaved.contains(a.getId()));
            list.add(new TrendingNewsDTO(dto, score));
        }

        list.sort((o1, o2) -> Double.compare(o2.trendingScore(), o1.trendingScore()));

        return list.stream().limit(boundedLimit).toList();
    }
}

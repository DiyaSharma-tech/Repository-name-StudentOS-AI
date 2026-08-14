package com.studentos.news.controller;

import com.studentos.common.ApiResponse;
import com.studentos.news.AINewsSummaryService;
import com.studentos.news.NewsRecommendationService;
import com.studentos.news.NewsSearchService;
import com.studentos.news.NewsService;
import com.studentos.news.NewsTrendingService;
import com.studentos.news.dto.AINewsSummaryDTO;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.NewsDetailDTO;
import com.studentos.news.dto.RecommendedNewsDTO;
import com.studentos.news.dto.TrendingNewsDTO;
import com.studentos.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService newsService;
    private final NewsSearchService searchService;
    private final NewsRecommendationService recommendationService;
    private final NewsTrendingService trendingService;
    private final AINewsSummaryService aiSummaryService;

    public NewsController(NewsService newsService,
                          NewsSearchService searchService,
                          NewsRecommendationService recommendationService,
                          NewsTrendingService trendingService,
                          AINewsSummaryService aiSummaryService) {
        this.newsService = newsService;
        this.searchService = searchService;
        this.recommendationService = recommendationService;
        this.trendingService = trendingService;
        this.aiSummaryService = aiSummaryService;
    }

    @GetMapping
    public ApiResponse<Page<NewsArticleDTO>> listNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo,
            @RequestParam(required = false) Boolean readOnly,
            @RequestParam(required = false) Boolean savedOnly,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(searchService.searchNews(
                userId, search, category, source, dateFrom, dateTo, readOnly, savedOnly, sort, page, size
        ));
    }

    @GetMapping("/{id}")
    public ApiResponse<NewsDetailDTO> getArticle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(newsService.getArticleDetail(userId, id));
    }

    @GetMapping("/recommended")
    public ApiResponse<List<RecommendedNewsDTO>> getRecommended(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(recommendationService.recommend(userId, limit));
    }

    @GetMapping("/trending")
    public ApiResponse<List<TrendingNewsDTO>> getTrending(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(trendingService.getTrending(userId, limit));
    }

    @GetMapping("/saved")
    public ApiResponse<Page<NewsArticleDTO>> getSaved(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(newsService.listSavedArticles(principal.id(), page, size));
    }

    @PostMapping("/{id}/save")
    public ApiResponse<Void> saveArticle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        newsService.saveArticle(principal.id(), id);
        return ApiResponse.successMessage("Article saved successfully");
    }

    @DeleteMapping("/{id}/save")
    public ApiResponse<Void> unsaveArticle(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        newsService.unsaveArticle(principal.id(), id);
        return ApiResponse.successMessage("Article removed from saved");
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        newsService.markAsRead(principal.id(), id);
        return ApiResponse.successMessage("Article marked as read");
    }

    @PostMapping("/{id}/summary")
    public ApiResponse<AINewsSummaryDTO> getSummary(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(aiSummaryService.summarize(userId, id));
    }
}

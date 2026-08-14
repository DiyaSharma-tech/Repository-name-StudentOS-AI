package com.studentos.news.controller;

import com.studentos.common.ApiResponse;
import com.studentos.news.NewsSearchService;
import com.studentos.news.NewsService;
import com.studentos.news.dto.AdminNewsRequest;
import com.studentos.news.dto.NewsAnalyticsDTO;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.NewsSourceDTO;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/news")
@PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','PLACEMENT_ADMIN','MODERATOR','CONTENT_MODERATOR')")
public class AdminNewsController {

    private final NewsService newsService;
    private final NewsSearchService searchService;

    public AdminNewsController(NewsService newsService, NewsSearchService searchService) {
        this.newsService = newsService;
        this.searchService = searchService;
    }

    @GetMapping
    public ApiResponse<Page<NewsArticleDTO>> listNews(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String source,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(searchService.searchNews(
                null, search, category, source, null, null, null, null, "latest", page, size
        ));
    }

    @PostMapping
    public ApiResponse<NewsArticleDTO> createNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid AdminNewsRequest request) {
        return ApiResponse.success(newsService.createArticleByAdmin(principal, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<NewsArticleDTO> updateNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid AdminNewsRequest request) {
        return ApiResponse.success(newsService.updateArticleByAdmin(principal, id, request));
    }

    @PostMapping("/{id}/archive")
    public ApiResponse<NewsArticleDTO> archiveNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(newsService.archiveArticleByAdmin(principal, id));
    }

    @PostMapping("/{id}/remove")
    public ApiResponse<NewsArticleDTO> removeNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(newsService.removeArticleByAdmin(principal, id));
    }

    @GetMapping("/sources")
    public ApiResponse<List<NewsSourceDTO>> listSources() {
        return ApiResponse.success(newsService.listSources());
    }

    @PutMapping("/sources/{id}/toggle")
    public ApiResponse<NewsSourceDTO> toggleSource(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ApiResponse.success(newsService.toggleSource(principal, id, active));
    }

    @GetMapping("/analytics")
    public ApiResponse<NewsAnalyticsDTO> getAnalytics() {
        return ApiResponse.success(newsService.getAnalytics());
    }
}

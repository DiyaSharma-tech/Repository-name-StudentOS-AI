package com.studentos.news;

import com.studentos.admin.AuditLogService;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.news.dto.AdminNewsRequest;
import com.studentos.news.dto.NewsAnalyticsDTO;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.dto.NewsDetailDTO;
import com.studentos.news.dto.NewsSourceDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.entity.NewsReadHistory;
import com.studentos.news.entity.NewsSource;
import com.studentos.news.entity.SavedNews;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.NewsSourceRepository;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.opportunity.OpportunityMatchService;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.security.UserPrincipal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class NewsService {

    private final NewsArticleRepository articleRepository;
    private final NewsSourceRepository sourceRepository;
    private final SavedNewsRepository savedNewsRepository;
    private final NewsReadHistoryRepository readHistoryRepository;
    private final ProfileRepository profileRepository;
    private final OpportunityRepository opportunityRepository;
    private final OpportunityMatchService opportunityMatchService;
    private final com.studentos.placement.repository.CompanyRepository companyRepository;
    private final NewsRecommendationService recommendationService;
    private final NewsUrlValidator urlValidator;
    private final NewsRateLimiter rateLimiter;
    private final AuditLogService auditLogService;

    public NewsService(NewsArticleRepository articleRepository,
                       NewsSourceRepository sourceRepository,
                       SavedNewsRepository savedNewsRepository,
                       NewsReadHistoryRepository readHistoryRepository,
                       ProfileRepository profileRepository,
                       OpportunityRepository opportunityRepository,
                       OpportunityMatchService opportunityMatchService,
                       com.studentos.placement.repository.CompanyRepository companyRepository,
                       NewsRecommendationService recommendationService,
                       NewsUrlValidator urlValidator,
                       NewsRateLimiter rateLimiter,
                       AuditLogService auditLogService) {
        this.articleRepository = articleRepository;
        this.sourceRepository = sourceRepository;
        this.savedNewsRepository = savedNewsRepository;
        this.readHistoryRepository = readHistoryRepository;
        this.profileRepository = profileRepository;
        this.opportunityRepository = opportunityRepository;
        this.opportunityMatchService = opportunityMatchService;
        this.companyRepository = companyRepository;
        this.recommendationService = recommendationService;
        this.urlValidator = urlValidator;
        this.rateLimiter = rateLimiter;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public NewsDetailDTO getArticleDetail(Long userId, Long articleId) {
        NewsArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));

        if (article.getStatus() == NewsArticle.Status.REMOVED) {
            throw new ResourceNotFoundException("News article is no longer available");
        }

        // Increment view count
        article.setViewCount(article.getViewCount() + 1);
        articleRepository.save(article);

        boolean isSaved = userId != null && savedNewsRepository.existsByUserIdAndNewsArticleId(userId, articleId);
        boolean isRead = userId != null && readHistoryRepository.existsByUserIdAndNewsArticleId(userId, articleId);

        StudentProfile profile = (userId != null) ? profileRepository.findByUserId(userId).orElse(null) : null;
        Set<String> skills = profile != null && profile.getSkills() != null
                ? profile.getSkills().stream().map(s -> s.toLowerCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet())
                : Collections.emptySet();
        Set<String> interests = profile != null && profile.getInterests() != null
                ? profile.getInterests().stream().map(i -> i.toLowerCase(Locale.ROOT)).collect(java.util.stream.Collectors.toSet())
                : Collections.emptySet();
        String careerGoal = profile != null && profile.getCareerGoal() != null ? profile.getCareerGoal() : "";
        String dreamCompany = profile != null && profile.getDreamCompany() != null ? profile.getDreamCompany() : "";

        NewsRecommendationService.RelevanceResult rel = recommendationService.calculateRelevance(
                article, skills, interests, careerGoal, dreamCompany);

        List<String> relatedSkills = extractRelatedSkills(article.getTitle() + " " + (article.getDescription() != null ? article.getDescription() : ""));
        List<NewsDetailDTO.RelatedOpportunityDTO> relatedOpps = findRelatedOpportunities(userId, article);

        return new NewsDetailDTO(
                article.getId(),
                article.getTitle(),
                article.getDescription(),
                article.getContent(),
                article.getSummary(),
                article.getUrl(),
                article.getImageUrl(),
                article.getSourceName(),
                article.getSourceUrl(),
                article.getAuthor(),
                article.getCategory(),
                article.getPublishedAt(),
                isRead,
                isSaved,
                article.getViewCount(),
                article.getSaveCount(),
                article.getShareCount(),
                rel.score(),
                rel.reason(),
                relatedSkills,
                relatedOpps
        );
    }

    @Transactional
    public boolean saveArticle(Long userId, Long articleId) {
        rateLimiter.check(userId, "save");
        NewsArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));

        if (savedNewsRepository.existsByUserIdAndNewsArticleId(userId, articleId)) {
            return true;
        }

        SavedNews saved = new SavedNews(userId, articleId);
        try {
            savedNewsRepository.save(saved);
            article.setSaveCount(article.getSaveCount() + 1);
            articleRepository.save(article);
            return true;
        } catch (DataIntegrityViolationException ex) {
            return true;
        }
    }

    @Transactional
    public boolean unsaveArticle(Long userId, Long articleId) {
        rateLimiter.check(userId, "save");
        NewsArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));

        if (savedNewsRepository.existsByUserIdAndNewsArticleId(userId, articleId)) {
            savedNewsRepository.deleteByUserIdAndNewsArticleId(userId, articleId);
            article.setSaveCount(Math.max(0, article.getSaveCount() - 1));
            articleRepository.save(article);
            return true;
        }
        return false;
    }

    @Transactional(readOnly = true)
    public Page<NewsArticleDTO> listSavedArticles(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50));
        Page<SavedNews> savedPage = savedNewsRepository.findByUserIdOrderBySavedAtDesc(userId, pageable);

        Set<Long> readIds = readHistoryRepository.findByUserId(userId).stream()
                .map(r -> r.getNewsArticleId()).collect(java.util.stream.Collectors.toSet());

        List<NewsArticleDTO> list = savedPage.getContent().stream()
                .map(s -> articleRepository.findById(s.getNewsArticleId()).orElse(null))
                .filter(a -> a != null && a.getStatus() == NewsArticle.Status.ACTIVE)
                .map(a -> NewsSearchService.toDto(a, readIds.contains(a.getId()), true))
                .toList();

        return new PageImpl<>(list, pageable, savedPage.getTotalElements());
    }

    @Transactional
    public void markAsRead(Long userId, Long articleId) {
        if (!articleRepository.existsById(articleId)) {
            throw new ResourceNotFoundException("News article not found");
        }
        if (!readHistoryRepository.existsByUserIdAndNewsArticleId(userId, articleId)) {
            try {
                readHistoryRepository.save(new NewsReadHistory(userId, articleId));
            } catch (DataIntegrityViolationException ignored) {}
        }
    }

    // ------------------------------------------------------------------
    // Admin Operations
    // ------------------------------------------------------------------

    @Transactional
    public NewsArticleDTO createArticleByAdmin(UserPrincipal actor, AdminNewsRequest request) {
        String safeUrl = urlValidator.requireSafe(request.url());

        NewsArticle article = new NewsArticle();
        article.setTitle(request.title().trim());
        article.setDescription(request.description());
        article.setContent(request.content());
        article.setSummary(request.summary());
        article.setUrl(safeUrl);
        article.setImageUrl(request.imageUrl());
        article.setSourceName(request.sourceName() != null && !request.sourceName().isBlank() ? request.sourceName() : "StudentOS Editorial");
        article.setSourceUrl(request.sourceUrl());
        article.setAuthor(request.author());
        article.setCategory(request.category() != null ? request.category() : NewsCategory.TECHNOLOGY);
        article.setPublishedAt(request.publishedAt() != null ? request.publishedAt() : LocalDateTime.now());
        article.setFetchedAt(LocalDateTime.now());
        article.setStatus(request.status() != null ? request.status() : NewsArticle.Status.ACTIVE);

        NewsArticle saved = articleRepository.save(article);
        auditLogService.record(actor, "NEWS_ARTICLE_CREATED", "NEWS_ARTICLE", saved.getId(), "Created article: " + saved.getTitle());

        return NewsSearchService.toDto(saved, false, false);
    }

    @Transactional
    public NewsArticleDTO updateArticleByAdmin(UserPrincipal actor, Long id, AdminNewsRequest request) {
        NewsArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));

        if (request.title() != null && !request.title().isBlank()) article.setTitle(request.title().trim());
        if (request.description() != null) article.setDescription(request.description());
        if (request.content() != null) article.setContent(request.content());
        if (request.summary() != null) article.setSummary(request.summary());
        if (request.url() != null && !request.url().isBlank()) article.setUrl(urlValidator.requireSafe(request.url()));
        if (request.imageUrl() != null) article.setImageUrl(request.imageUrl());
        if (request.sourceName() != null && !request.sourceName().isBlank()) article.setSourceName(request.sourceName());
        if (request.sourceUrl() != null) article.setSourceUrl(request.sourceUrl());
        if (request.author() != null) article.setAuthor(request.author());
        if (request.category() != null) article.setCategory(request.category());
        if (request.publishedAt() != null) article.setPublishedAt(request.publishedAt());
        if (request.status() != null) article.setStatus(request.status());

        NewsArticle saved = articleRepository.save(article);
        auditLogService.record(actor, "NEWS_ARTICLE_UPDATED", "NEWS_ARTICLE", saved.getId(), "Updated article: " + saved.getTitle());

        return NewsSearchService.toDto(saved, false, false);
    }

    @Transactional
    public NewsArticleDTO archiveArticleByAdmin(UserPrincipal actor, Long id) {
        NewsArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));
        article.setStatus(NewsArticle.Status.ARCHIVED);
        NewsArticle saved = articleRepository.save(article);
        auditLogService.record(actor, "NEWS_ARTICLE_ARCHIVED", "NEWS_ARTICLE", id, "Archived article #" + id);
        return NewsSearchService.toDto(saved, false, false);
    }

    @Transactional
    public NewsArticleDTO removeArticleByAdmin(UserPrincipal actor, Long id) {
        NewsArticle article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("News article not found"));
        article.setStatus(NewsArticle.Status.REMOVED);
        NewsArticle saved = articleRepository.save(article);
        auditLogService.record(actor, "NEWS_ARTICLE_REMOVED", "NEWS_ARTICLE", id, "Removed article #" + id);
        return NewsSearchService.toDto(saved, false, false);
    }

    @Transactional(readOnly = true)
    public List<NewsSourceDTO> listSources() {
        return sourceRepository.findAll().stream()
                .map(s -> new NewsSourceDTO(s.getId(), s.getName(), s.getBaseUrl(), s.getSourceType(), s.isActive(), s.getCreatedAt(), s.getUpdatedAt()))
                .toList();
    }

    @Transactional
    public NewsSourceDTO toggleSource(UserPrincipal actor, Long sourceId, boolean active) {
        NewsSource source = sourceRepository.findById(sourceId)
                .orElseThrow(() -> new ResourceNotFoundException("News source not found"));
        source.setActive(active);
        sourceRepository.save(source);
        auditLogService.record(actor, "NEWS_SOURCE_TOGGLED", "NEWS_SOURCE", sourceId, "Set active=" + active + " for " + source.getName());
        return new NewsSourceDTO(source.getId(), source.getName(), source.getBaseUrl(), source.getSourceType(), source.isActive(), source.getCreatedAt(), source.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public NewsAnalyticsDTO getAnalytics() {
        long totalArticles = articleRepository.count();
        long activeArticles = articleRepository.countByStatus(NewsArticle.Status.ACTIVE);
        long archivedArticles = articleRepository.countByStatus(NewsArticle.Status.ARCHIVED);
        long totalSources = sourceRepository.count();
        long activeSources = sourceRepository.countByActiveTrue();
        long totalReads = readHistoryRepository.count();
        long totalSaves = savedNewsRepository.count();

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (NewsCategory category : NewsCategory.values()) {
            byCategory.put(category.name(), 0L);
        }
        for (Object[] row : articleRepository.countArticlesGroupedByCategory()) {
            NewsCategory category = (NewsCategory) row[0];
            Number count = (Number) row[1];
            byCategory.put(category.name(), count.longValue());
        }

        Map<String, Long> bySource = new LinkedHashMap<>();
        for (NewsSource source : sourceRepository.findAll()) {
            bySource.put(source.getName(), 0L);
        }
        for (Object[] row : articleRepository.countArticlesGroupedBySource()) {
            String sourceName = (String) row[0];
            Number count = (Number) row[1];
            if (sourceName != null) {
                bySource.put(sourceName, count.longValue());
            }
        }

        return new NewsAnalyticsDTO(
                totalArticles, activeArticles, archivedArticles, totalSources, activeSources,
                totalReads, totalSaves, byCategory, bySource
        );
    }

    private List<String> extractRelatedSkills(String text) {
        List<String> found = new ArrayList<>();
        String[] pool = {"Java", "Spring Boot", "Python", "React", "TypeScript", "JavaScript", "Docker", "Kubernetes", "AWS", "SQL", "PostgreSQL", "MySQL", "Cybersecurity", "DevOps", "AI", "Machine Learning", "Microservices", "System Design"};
        String lower = text.toLowerCase(Locale.ROOT);
        for (String skill : pool) {
            if (lower.contains(skill.toLowerCase(Locale.ROOT))) {
                found.add(skill);
            }
        }
        return found.isEmpty() ? List.of("Software Engineering", "Career Growth") : found;
    }

    private List<NewsDetailDTO.RelatedOpportunityDTO> findRelatedOpportunities(Long userId, NewsArticle article) {
        List<Opportunity> candidates = opportunityRepository.findByStatus(Opportunity.Status.ACTIVE);
        if (candidates.isEmpty()) return Collections.emptyList();

        String articleText = (article.getTitle() + " " + (article.getDescription() != null ? article.getDescription() : "")).toLowerCase(Locale.ROOT);

        return candidates.stream()
                .filter(o -> {
                    String role = (o.getRole() != null ? o.getRole() : "").toLowerCase(Locale.ROOT);
                    String companyName = o.getCompanyId() != null
                            ? companyRepository.findById(o.getCompanyId()).map(c -> c.getName().toLowerCase(Locale.ROOT)).orElse("")
                            : "";
                    return (!role.isBlank() && articleText.contains(role))
                            || (!companyName.isBlank() && articleText.contains(companyName))
                            || article.getCategory().name().contains("PLACEMENT");
                })
                .limit(3)
                .map(o -> {
                    Integer score = (userId != null) ? opportunityMatchService.match(userId, o).overallMatch() : 80;
                    String companyName = o.getCompanyId() != null
                            ? companyRepository.findById(o.getCompanyId()).map(c -> c.getName()).orElse("Organization")
                            : "Organization";
                    return new NewsDetailDTO.RelatedOpportunityDTO(
                            o.getId(), o.getTitle(), o.getRole(), companyName, o.getLocation(), o.getType().name(), score
                    );
                })
                .toList();
    }
}

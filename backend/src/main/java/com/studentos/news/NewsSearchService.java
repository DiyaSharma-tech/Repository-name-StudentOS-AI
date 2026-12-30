package com.studentos.news;

import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import com.studentos.news.repository.NewsArticleRepository;
import com.studentos.news.repository.NewsReadHistoryRepository;
import com.studentos.news.repository.SavedNewsRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NewsSearchService {

    private final NewsArticleRepository articleRepository;
    private final SavedNewsRepository savedNewsRepository;
    private final NewsReadHistoryRepository readHistoryRepository;

    public NewsSearchService(NewsArticleRepository articleRepository,
                             SavedNewsRepository savedNewsRepository,
                             NewsReadHistoryRepository readHistoryRepository) {
        this.articleRepository = articleRepository;
        this.savedNewsRepository = savedNewsRepository;
        this.readHistoryRepository = readHistoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<NewsArticleDTO> searchNews(Long userId, String query, String categoryStr, String source,
                                          LocalDateTime dateFrom, LocalDateTime dateTo,
                                          Boolean readOnly, Boolean savedOnly,
                                          String sortBy, int page, int size) {
        int boundedPage = Math.max(0, page);
        int boundedSize = Math.min(Math.max(1, size), 100);

        Sort sort = resolveSort(sortBy);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize, sort);

        NewsCategory category = null;
        if (categoryStr != null && !categoryStr.isBlank() && !"ALL".equalsIgnoreCase(categoryStr)) {
            category = NewsCategory.fromString(categoryStr);
        }

        Set<Long> savedArticleIds = (userId != null && (savedOnly != null || readOnly != null))
                ? savedNewsRepository.findByUserId(userId).stream()
                .map(s -> s.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();

        Set<Long> readArticleIds = (userId != null && readOnly != null)
                ? readHistoryRepository.findByUserId(userId).stream()
                .map(r -> r.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();

        final NewsCategory finalCategory = category;
        Specification<NewsArticle> spec = (root, q, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("status"), NewsArticle.Status.ACTIVE));

            if (finalCategory != null) {
                predicates.add(cb.equal(root.get("category"), finalCategory));
            }

            if (source != null && !source.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("sourceName")), "%" + source.trim().toLowerCase(Locale.ROOT) + "%"));
            }

            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishedAt"), dateFrom));
            }

            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("publishedAt"), dateTo));
            }

            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate titleP = cb.like(cb.lower(root.get("title")), pattern);
                Predicate descP = cb.like(cb.lower(root.get("description")), pattern);
                Predicate sourceP = cb.like(cb.lower(root.get("sourceName")), pattern);
                Predicate authorP = cb.like(cb.lower(root.get("author")), pattern);
                predicates.add(cb.or(titleP, descP, sourceP, authorP));
            }

            if (savedOnly != null) {
                if (savedOnly) {
                    if (savedArticleIds.isEmpty()) {
                        predicates.add(cb.disjunction());
                    } else {
                        predicates.add(root.get("id").in(savedArticleIds));
                    }
                } else if (!savedArticleIds.isEmpty()) {
                    predicates.add(cb.not(root.get("id").in(savedArticleIds)));
                }
            }

            if (readOnly != null) {
                if (readOnly) {
                    if (readArticleIds.isEmpty()) {
                        predicates.add(cb.disjunction());
                    } else {
                        predicates.add(root.get("id").in(readArticleIds));
                    }
                } else {
                    if (!readArticleIds.isEmpty()) {
                        predicates.add(cb.not(root.get("id").in(readArticleIds)));
                    }
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<NewsArticle> articlePage = articleRepository.findAll(spec, pageable);

        Set<Long> userSaved = (userId != null)
                ? savedNewsRepository.findByUserId(userId).stream()
                .map(s -> s.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();

        Set<Long> userRead = (userId != null)
                ? readHistoryRepository.findByUserId(userId).stream()
                .map(r -> r.getNewsArticleId()).collect(Collectors.toSet())
                : Collections.emptySet();

        List<NewsArticleDTO> dtoList = articlePage.getContent().stream()
                .map(a -> toDto(a, userRead.contains(a.getId()), userSaved.contains(a.getId())))
                .toList();

        return new PageImpl<>(dtoList, pageable, articlePage.getTotalElements());
    }

    private Sort resolveSort(String sortBy) {
        if (sortBy == null) return Sort.by("publishedAt").descending();
        return switch (sortBy.trim().toLowerCase(Locale.ROOT)) {
            case "oldest" -> Sort.by("publishedAt").ascending();
            case "views" -> Sort.by("viewCount").descending().and(Sort.by("publishedAt").descending());
            case "saves" -> Sort.by("saveCount").descending().and(Sort.by("publishedAt").descending());
            case "trending" -> Sort.by("viewCount").descending().and(Sort.by("publishedAt").descending());
            case "latest" -> Sort.by("publishedAt").descending();
            default -> Sort.by("publishedAt").descending();
        };
    }

    public static NewsArticleDTO toDto(NewsArticle a, boolean read, boolean saved) {
        return new NewsArticleDTO(
                a.getId(),
                a.getTitle(),
                a.getDescription(),
                a.getSummary(),
                a.getUrl(),
                a.getImageUrl(),
                a.getSourceName(),
                a.getSourceUrl(),
                a.getAuthor(),
                a.getCategory(),
                a.getPublishedAt(),
                read,
                saved,
                a.getViewCount(),
                a.getSaveCount(),
                a.getShareCount()
        );
    }
}

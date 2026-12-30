package com.studentos.news.repository;

import com.studentos.news.entity.NewsArticle;
import com.studentos.news.entity.NewsCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NewsArticleRepository extends JpaRepository<NewsArticle, Long>, JpaSpecificationExecutor<NewsArticle> {

    Optional<NewsArticle> findByExternalId(String externalId);

    Optional<NewsArticle> findByUrl(String url);

    boolean existsByUrl(String url);

    boolean existsByExternalId(String externalId);

    Page<NewsArticle> findByStatus(NewsArticle.Status status, Pageable pageable);

    Page<NewsArticle> findByStatusAndCategory(NewsArticle.Status status, NewsCategory category, Pageable pageable);

    List<NewsArticle> findTop100ByStatusOrderByPublishedAtDesc(NewsArticle.Status status);

    @Query("SELECT a FROM NewsArticle a WHERE a.status = :status AND a.publishedAt >= :since ORDER BY (a.viewCount * 1.0 + a.saveCount * 3.0 + a.shareCount * 2.0) DESC, a.publishedAt DESC")
    List<NewsArticle> findTrendingArticles(@Param("status") NewsArticle.Status status, @Param("since") LocalDateTime since, Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE NewsArticle a SET a.viewCount = a.viewCount + 1 WHERE a.id = :articleId")
    int incrementViewCount(@Param("articleId") Long articleId);

    long countByStatus(NewsArticle.Status status);

    long countByCategory(NewsCategory category);
}

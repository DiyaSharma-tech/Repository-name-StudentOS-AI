package com.studentos.news.repository;

import com.studentos.news.entity.NewsReadHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NewsReadHistoryRepository extends JpaRepository<NewsReadHistory, Long> {

    boolean existsByUserIdAndNewsArticleId(Long userId, Long newsArticleId);

    Optional<NewsReadHistory> findByUserIdAndNewsArticleId(Long userId, Long newsArticleId);

    List<NewsReadHistory> findByUserId(Long userId);

    List<NewsReadHistory> findByUserIdAndNewsArticleIdIn(Long userId, java.util.Collection<Long> newsArticleIds);

    Page<NewsReadHistory> findByUserIdOrderByReadAtDesc(Long userId, Pageable pageable);

    long countByUserId(Long userId);

    long countByNewsArticleId(Long newsArticleId);
}

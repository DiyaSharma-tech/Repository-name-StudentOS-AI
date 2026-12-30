package com.studentos.news.repository;

import com.studentos.news.entity.SavedNews;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedNewsRepository extends JpaRepository<SavedNews, Long> {

    boolean existsByUserIdAndNewsArticleId(Long userId, Long newsArticleId);

    Optional<SavedNews> findByUserIdAndNewsArticleId(Long userId, Long newsArticleId);

    void deleteByUserIdAndNewsArticleId(Long userId, Long newsArticleId);

    Page<SavedNews> findByUserIdOrderBySavedAtDesc(Long userId, Pageable pageable);

    List<SavedNews> findByUserId(Long userId);

    List<SavedNews> findByUserIdAndNewsArticleIdIn(Long userId, java.util.Collection<Long> newsArticleIds);

    long countByUserId(Long userId);

    long countByNewsArticleId(Long newsArticleId);
}

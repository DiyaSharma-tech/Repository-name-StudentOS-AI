package com.studentos.community.repository;

import com.studentos.community.entity.SavedPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SavedPostRepository extends JpaRepository<SavedPost, Long> {
    boolean existsByUserIdAndPostId(Long userId, Long postId);
    void deleteByUserIdAndPostId(Long userId, Long postId);
    List<SavedPost> findByUserIdOrderBySavedAtDesc(Long userId);
    Page<SavedPost> findByUserIdOrderBySavedAtDesc(Long userId, Pageable pageable);
    long countByUserId(Long userId);
}

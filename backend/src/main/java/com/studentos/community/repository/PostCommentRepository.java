package com.studentos.community.repository;

import com.studentos.community.entity.PostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostCommentRepository extends JpaRepository<PostComment, Long> {
    Page<PostComment> findByPostIdAndDeletedAtIsNullOrderByCreatedAtAsc(Long postId, Pageable pageable);
    Page<PostComment> findByPostIdAndParentCommentIdIsNullAndDeletedAtIsNullOrderByCreatedAtAsc(Long postId, Pageable pageable);
    List<PostComment> findByParentCommentIdAndDeletedAtIsNullOrderByCreatedAtAsc(Long parentCommentId);
    List<PostComment> findByUserIdAndDeletedAtIsNull(Long userId);
    long countByPostIdAndDeletedAtIsNull(Long postId);
    long countByUserIdAndDeletedAtIsNull(Long userId);
    Page<PostComment> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByDeletedAtIsNull();
}

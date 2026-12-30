package com.studentos.community.repository;

import com.studentos.community.entity.PostAnswer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostAnswerRepository extends JpaRepository<PostAnswer, Long> {
    List<PostAnswer> findByPostIdAndDeletedAtIsNullOrderByIsAcceptedDescCreatedAtAsc(Long postId);
    Page<PostAnswer> findByPostIdAndDeletedAtIsNull(Long postId, Pageable pageable);
    Optional<PostAnswer> findByPostIdAndIsAcceptedTrue(Long postId);
    long countByPostIdAndDeletedAtIsNull(Long postId);
    long countByUserIdAndDeletedAtIsNull(Long userId);
    List<PostAnswer> findByUserIdAndDeletedAtIsNull(Long userId);
}

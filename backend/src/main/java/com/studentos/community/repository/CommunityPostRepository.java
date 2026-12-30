package com.studentos.community.repository;

import com.studentos.community.entity.CommunityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

@Repository
public interface CommunityPostRepository extends JpaRepository<CommunityPost, Long>, JpaSpecificationExecutor<CommunityPost> {
    Page<CommunityPost> findByDeletedAtIsNullOrderByCreatedAtDesc(Pageable pageable);
    Page<CommunityPost> findByCommunityIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long communityId, Pageable pageable);
    Page<CommunityPost> findByCommunityIdInAndDeletedAtIsNullOrderByCreatedAtDesc(List<Long> communityIds, Pageable pageable);
    Page<CommunityPost> findByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId, Pageable pageable);
    Page<CommunityPost> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByDeletedAtIsNull();
    long countByCommunityId(Long communityId);
    long countByCommunityIdAndDeletedAtIsNull(Long communityId);

    @Query("select p.communityId, count(p) from CommunityPost p where p.deletedAt is null group by p.communityId")
    List<Object[]> countVisiblePostsByCommunity();
    long countByUserIdAndDeletedAtIsNull(Long userId);
}

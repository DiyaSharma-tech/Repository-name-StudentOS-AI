package com.studentos.community.repository;

import com.studentos.community.entity.CommunityMember;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommunityMemberRepository extends JpaRepository<CommunityMember, Long> {
    Optional<CommunityMember> findByCommunityIdAndUserId(Long communityId, Long userId);
    boolean existsByCommunityIdAndUserIdAndStatus(Long communityId, Long userId, CommunityMember.Status status);
    long countByCommunityIdAndStatus(Long communityId, CommunityMember.Status status);

    @Query("select m.communityId, count(m) from CommunityMember m where m.status = :status group by m.communityId")
    List<Object[]> countMembersByCommunity(@Param("status") CommunityMember.Status status);
    Page<CommunityMember> findByCommunityIdAndStatus(Long communityId, CommunityMember.Status status, Pageable pageable);
    Page<CommunityMember> findByCommunityId(Long communityId, Pageable pageable);
    List<CommunityMember> findByUserIdAndStatus(Long userId, CommunityMember.Status status);
    List<CommunityMember> findByCommunityIdAndRole(Long communityId, CommunityMember.Role role);
}

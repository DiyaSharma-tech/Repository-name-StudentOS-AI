package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.OpportunityApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.Collection;

public interface OpportunityApplicationRepository extends JpaRepository<OpportunityApplication, Long>, JpaSpecificationExecutor<OpportunityApplication> {

    List<OpportunityApplication> findByUserIdOrderByAppliedAtDesc(Long userId);

    Page<OpportunityApplication> findByUserId(Long userId, Pageable pageable);

    Page<OpportunityApplication> findByUserIdAndStatus(Long userId, OpportunityApplication.Status status, Pageable pageable);

    Optional<OpportunityApplication> findByUserIdAndOpportunityId(Long userId, Long opportunityId);

    List<OpportunityApplication> findByUserIdAndOpportunityIdIn(Long userId, List<Long> opportunityIds);

    List<OpportunityApplication> findByOpportunityIdInAndStatusIn(
            Collection<Long> opportunityIds, Collection<OpportunityApplication.Status> statuses);

    Optional<OpportunityApplication> findByUserIdAndId(Long userId, Long id);

    List<OpportunityApplication> findByOpportunityId(Long opportunityId);

    Page<OpportunityApplication> findByOpportunityId(Long opportunityId, Pageable pageable);

    Page<OpportunityApplication> findByOpportunityIdAndStatus(Long opportunityId, OpportunityApplication.Status status, Pageable pageable);

    boolean existsByUserIdAndOpportunityId(Long userId, Long opportunityId);

    long countByOpportunityId(Long opportunityId);

    long countByStatus(OpportunityApplication.Status status);
}

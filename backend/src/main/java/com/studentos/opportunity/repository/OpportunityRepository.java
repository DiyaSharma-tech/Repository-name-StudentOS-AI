package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long>,
        JpaSpecificationExecutor<Opportunity> {

    Optional<Opportunity> findBySourceAndSourceOpportunityId(Opportunity.Source source, String sourceOpportunityId);

    List<Opportunity> findBySourceAndStatusNot(Opportunity.Source source, Opportunity.Status status);

    List<Opportunity> findByStatus(Opportunity.Status status);

    long countByStatus(Opportunity.Status status);

    Optional<Opportunity> findFirstByStatusAndApplicationDeadlineGreaterThanEqualAndApplicationDeadlineLessThanOrderByApplicationDeadlineAsc(
            Opportunity.Status status, LocalDateTime from, LocalDateTime to);
}

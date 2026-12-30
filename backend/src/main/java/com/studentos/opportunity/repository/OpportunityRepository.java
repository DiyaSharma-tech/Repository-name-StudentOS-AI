package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long>,
        JpaSpecificationExecutor<Opportunity> {

    Optional<Opportunity> findBySourceAndSourceOpportunityId(Opportunity.Source source, String sourceOpportunityId);

    List<Opportunity> findBySourceAndStatusNot(Opportunity.Source source, Opportunity.Status status);

    List<Opportunity> findByStatus(Opportunity.Status status);

    List<Opportunity> findByStatusAndApplicationDeadlineBetween(
            Opportunity.Status status, java.time.LocalDateTime start, java.time.LocalDateTime end);

    long countByStatus(Opportunity.Status status);
}

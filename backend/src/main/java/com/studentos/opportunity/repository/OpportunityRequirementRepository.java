package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.OpportunityRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OpportunityRequirementRepository extends JpaRepository<OpportunityRequirement, Long> {

    Optional<OpportunityRequirement> findByOpportunityId(Long opportunityId);

    List<OpportunityRequirement> findByOpportunityIdIn(List<Long> opportunityIds);
}

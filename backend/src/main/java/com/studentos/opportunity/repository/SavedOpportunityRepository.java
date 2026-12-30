package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.SavedOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SavedOpportunityRepository extends JpaRepository<SavedOpportunity, Long> {

    List<SavedOpportunity> findByUserIdOrderBySavedAtDesc(Long userId);

    Optional<SavedOpportunity> findByUserIdAndOpportunityId(Long userId, Long opportunityId);

    boolean existsByUserIdAndOpportunityId(Long userId, Long opportunityId);\n\n    List<SavedOpportunity> findByUserIdAndOpportunityIdIn(Long userId, List<Long> opportunityIds);

    void deleteByUserIdAndOpportunityId(Long userId, Long opportunityId);
}

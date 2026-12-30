package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.SavedOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;

public interface SavedOpportunityRepository extends JpaRepository<SavedOpportunity, Long> {

    List<SavedOpportunity> findByUserIdOrderBySavedAtDesc(Long userId);

    List<SavedOpportunity> findByUserIdAndOpportunityIdIn(Long userId, Collection<Long> opportunityIds);

    List<SavedOpportunity> findByOpportunityIdIn(Collection<Long> opportunityIds);

    Optional<SavedOpportunity> findByUserIdAndOpportunityId(Long userId, Long opportunityId);

    boolean existsByUserIdAndOpportunityId(Long userId, Long opportunityId);

    void deleteByUserIdAndOpportunityId(Long userId, Long opportunityId);
}

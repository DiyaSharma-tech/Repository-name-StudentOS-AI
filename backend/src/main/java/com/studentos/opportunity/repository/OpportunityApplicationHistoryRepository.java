package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.OpportunityApplicationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OpportunityApplicationHistoryRepository extends JpaRepository<OpportunityApplicationHistory, Long> {

    List<OpportunityApplicationHistory> findByApplicationIdOrderByChangedAtAsc(Long applicationId);

    List<OpportunityApplicationHistory> findByApplicationIdInOrderByChangedAtAsc(
            java.util.Collection<Long> applicationIds);
}

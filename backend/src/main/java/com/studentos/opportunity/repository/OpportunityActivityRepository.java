package com.studentos.opportunity.repository;

import com.studentos.opportunity.entity.OpportunityActivity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpportunityActivityRepository extends JpaRepository<OpportunityActivity, Long> {

    boolean existsByUserIdAndOpportunityIdAndActivityType(Long userId, Long opportunityId,
                                                          OpportunityActivity.ActivityType activityType);
}

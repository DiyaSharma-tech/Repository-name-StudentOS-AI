package com.studentos.opportunity;

import com.studentos.activity.ActivityEntityType;
import com.studentos.activity.ActivityEventService;
import com.studentos.activity.ActivityEventType;
import com.studentos.opportunity.entity.OpportunityActivity;
import com.studentos.opportunity.repository.OpportunityActivityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

/**
 * Minimal activity log (US-OPP-17). Each (user, opportunity, activity) is
 * recorded at most once, and synchronized with central ActivityEventService.
 */
@Service
public class OpportunityActivityService {

    private final OpportunityActivityRepository activityRepository;
    private final ActivityEventService activityEventService;

    @Autowired
    public OpportunityActivityService(OpportunityActivityRepository activityRepository,
                                      ActivityEventService activityEventService) {
        this.activityRepository = activityRepository;
        this.activityEventService = activityEventService;
    }

    public OpportunityActivityService(OpportunityActivityRepository activityRepository) {
        this(activityRepository, null);
    }

    @Transactional
    public void record(Long userId, Long opportunityId, OpportunityActivity.ActivityType type) {
        if (activityRepository.existsByUserIdAndOpportunityIdAndActivityType(
                userId, opportunityId, type)) {
            return;
        }
        activityRepository.save(new OpportunityActivity(userId, opportunityId, type));

        if (activityEventService != null) {
            ActivityEventType eventType = switch (type) {
                case VIEWED -> ActivityEventType.OPPORTUNITY_VIEWED;
                case SAVED -> ActivityEventType.OPPORTUNITY_SAVED;
                case APPLIED -> ActivityEventType.OPPORTUNITY_APPLIED;
                case REJECTED, OFFERED -> ActivityEventType.APPLICATION_STATUS_CHANGED;
            };
            activityEventService.recordServerEvent(
                    userId,
                    eventType,
                    ActivityEntityType.OPPORTUNITY,
                    opportunityId,
                    "Opportunity " + type.name().toLowerCase(),
                    Collections.emptyMap(),
                    null
            );
        }
    }
}

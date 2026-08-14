package com.studentos.opportunity;

import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.repository.PlacementNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Deadline reminders (US-OPP-13/36/66). Only students who saved or applied
 * to an opportunity are notified - never everyone. Runs once a day plus a
 * single pass shortly after startup so reminders can be observed without
 * waiting for the cron schedule.
 */
@Service
public class DeadlineReminderService {

    private static final Logger log = LoggerFactory.getLogger(DeadlineReminderService.class);

    private final SavedOpportunityRepository savedOpportunityRepository;
    private final OpportunityApplicationRepository applicationRepository;
    private final OpportunityRepository opportunityRepository;
    private final PlacementNotificationService notificationService;
    private final PlacementNotificationRepository notificationRepository;

    private final boolean enabled;

    public DeadlineReminderService(SavedOpportunityRepository savedOpportunityRepository,
                                   OpportunityApplicationRepository applicationRepository,
                                   OpportunityRepository opportunityRepository,
                                   PlacementNotificationService notificationService,
                                   PlacementNotificationRepository notificationRepository,
                                   @Value("${studentos.opportunity.deadline-notifications.enabled:true}") boolean enabled) {
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.applicationRepository = applicationRepository;
        this.opportunityRepository = opportunityRepository;
        this.notificationService = notificationService;
        this.notificationRepository = notificationRepository;
        this.enabled = enabled;
    }

    @Scheduled(cron = "0 30 5 * * *")
    @Transactional
    public void scheduledRun() {
        run();
    }

    @org.springframework.context.event.EventListener(
            org.springframework.boot.context.event.ApplicationReadyEvent.class)
    @Transactional
    public void runOnStartup() {
        run();
    }

    @Transactional
    public void run() {
        if (!enabled) return;
        LocalDate today = LocalDate.now();
        Set<Long> opportunityIds = new LinkedHashSet<>();
        Set<Long> userIds = new LinkedHashSet<>();
        savedOpportunityRepository.findAll().forEach(s -> {
            opportunityIds.add(s.getOpportunityId());
            userIds.add(s.getUserId());
        });
        applicationRepository.findAll().forEach(a -> {
            if (a.getStatus() == OpportunityApplication.Status.INTERESTED
                    || a.getStatus() == OpportunityApplication.Status.APPLIED
                    || a.getStatus() == OpportunityApplication.Status.SHORTLISTED
                    || a.getStatus() == OpportunityApplication.Status.INTERVIEW) {
                opportunityIds.add(a.getOpportunityId());
                userIds.add(a.getUserId());
            }
        });
        int sent = 0;
        for (Long userId : userIds) {
            for (Long opportunityId : opportunityIds) {
                if (!isInterested(userId, opportunityId)) continue;
                Opportunity opportunity = opportunityRepository.findById(opportunityId).orElse(null);
                if (opportunity == null) continue;
                if (opportunity.effectiveStatus(LocalDateTime.now()) != Opportunity.Status.ACTIVE) continue;
                if (opportunity.getApplicationDeadline() == null) continue;
                long days = java.time.temporal.ChronoUnit.DAYS.between(
                        today, opportunity.getApplicationDeadline().toLocalDate());
                if (days == 7 || days == 3 || days == 1) {
                    String type = "OPP_DEADLINE_" + days;
                    if (notificationRepository.existsByUserIdAndTypeAndReferenceId(
                            userId, type, opportunityId)) {
                        continue;
                    }
                    notificationService.notify(userId, type, "Deadline reminder",
                            "The application deadline for " + opportunity.getTitle()
                                    + " is in " + days + " day" + (days == 1 ? "" : "s") + ".",
                            opportunityId);
                    sent++;
                }
            }
        }
        if (sent > 0) {
            log.info("Opportunity deadline reminders sent: {}", sent);
        }
    }

    private boolean isInterested(Long userId, Long opportunityId) {
        if (savedOpportunityRepository.existsByUserIdAndOpportunityId(userId, opportunityId)) {
            return true;
        }
        return applicationRepository.findByUserIdAndOpportunityId(userId, opportunityId)
                .map(a -> a.getStatus() == OpportunityApplication.Status.INTERESTED
                        || a.getStatus() == OpportunityApplication.Status.APPLIED
                        || a.getStatus() == OpportunityApplication.Status.SHORTLISTED
                        || a.getStatus() == OpportunityApplication.Status.INTERVIEW)
                .orElse(false);
    }
}

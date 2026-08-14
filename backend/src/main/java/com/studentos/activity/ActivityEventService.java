package com.studentos.activity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ActivityEventService {

    private static final Logger log = LoggerFactory.getLogger(ActivityEventService.class);
    private static final Set<String> SENSITIVE_KEYS = Set.of(
            "password", "token", "jwt", "secret", "apikey", "api_key", "authorization", "bearer"
    );

    private final ActivityEventRepository activityEventRepository;
    private final ActivityService legacyActivityService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public ActivityEventService(ActivityEventRepository activityEventRepository,
                                ActivityService legacyActivityService,
                                UserRepository userRepository,
                                ObjectMapper objectMapper) {
        this.activityEventRepository = activityEventRepository;
        this.legacyActivityService = legacyActivityService;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ActivityEvent recordServerEvent(Long userId,
                                           ActivityEventType eventType,
                                           ActivityEntityType entityType,
                                           Long entityId,
                                           String title,
                                           Map<String, Object> metadata,
                                           String ipAddress) {
        if (userId == null || eventType == null) return null;

        ActivityEntityType resolvedEntity = (entityType != null) ? entityType : eventType.getDefaultEntityType();
        String safeTitle = (title != null && !title.isBlank()) ? title.trim() : formatDefaultTitle(eventType, resolvedEntity, entityId);
        String metaJson = sanitizeAndSerializeMetadata(metadata);

        // Debounce identical rapid events (within 5 seconds)
        if (entityId != null) {
            LocalDateTime debounceWindow = LocalDateTime.now().minusSeconds(5);
            List<ActivityEvent> recent = activityEventRepository.findByUserIdAndEventTypeAndEntityIdAndCreatedAtAfter(
                    userId, eventType, entityId, debounceWindow
            );
            if (!recent.isEmpty()) {
                return recent.get(0);
            }
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            log.warn("Cannot record activity event: user #{} not found", userId);
            return null;
        }

        ActivityEvent event = new ActivityEvent();
        event.setUser(user);
        event.setEventType(eventType);
        event.setEntityType(resolvedEntity);
        event.setEntityId(entityId);
        event.setTitle(safeTitle);
        event.setMetadata(metaJson);
        event.setIpAddress(ipAddress);

        ActivityEvent saved = activityEventRepository.save(event);

        // Keep legacy activity feed in sync
        try {
            legacyActivityService.record(userId, eventType.name(), safeTitle, entityId);
        } catch (Exception ex) {
            log.debug("Legacy activity sync non-critical warning: {}", ex.getMessage());
        }

        return saved;
    }

    @Transactional
    public ActivityEvent recordClientEvent(Long userId, ActivityDtos.ClientActivityRequest request, String ipAddress) {
        if (request.eventType() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Event type is required");
        }

        // Enforce Server-Only Protection
        if (!request.eventType().isClientAllowed()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Event type '" + request.eventType() + "' cannot be submitted directly by client");
        }

        ActivityEntityType resolvedEntity = (request.entityType() != null)
                ? request.entityType() : request.eventType().getDefaultEntityType();

        // Validate entity type compatibility
        if (request.entityType() != null && request.entityType() != request.eventType().getDefaultEntityType()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Event type " + request.eventType() + " is incompatible with entity type " + request.entityType());
        }

        return recordServerEvent(
                userId,
                request.eventType(),
                resolvedEntity,
                request.entityId(),
                request.title(),
                request.metadata(),
                ipAddress
        );
    }

    @Transactional(readOnly = true)
    public Page<ActivityDtos.ActivityEventView> getUserActivityTimeline(Long userId,
                                                                       ActivityEventType filterType,
                                                                       LocalDateTime start,
                                                                       LocalDateTime end,
                                                                       Pageable pageable) {
        Page<ActivityEvent> page;
        if (filterType != null) {
            page = activityEventRepository.findByUserIdAndEventTypeOrderByCreatedAtDesc(userId, filterType, pageable);
        } else if (start != null && end != null) {
            page = activityEventRepository.findByUserIdAndCreatedAtBetweenOrderByCreatedAtDesc(userId, start, end, pageable);
        } else {
            page = activityEventRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        }

        return page.map(e -> new ActivityDtos.ActivityEventView(
                e.getId(),
                e.getUser().getId(),
                e.getEventType(),
                e.getEntityType(),
                e.getEntityId(),
                e.getTitle(),
                e.getMetadata(),
                e.getCreatedAt()
        ));
    }

    @Transactional(readOnly = true)
    public ActivityDtos.ActivityAnalyticsView getAdminAnalytics() {
        LocalDateTime now = LocalDateTime.now();
        long dau = activityEventRepository.countDistinctActiveUsersSince(now.minusDays(1));
        long wau = activityEventRepository.countDistinctActiveUsersSince(now.minusDays(7));
        long mau = activityEventRepository.countDistinctActiveUsersSince(now.minusDays(30));
        long totalEvents = activityEventRepository.count();

        long oppViews = activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_VIEWED);
        long oppSaved = activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_SAVED);
        long oppApplied = activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_APPLIED);

        long commViews = activityEventRepository.countByEventType(ActivityEventType.COMMUNITY_VIEWED);
        long commJoined = activityEventRepository.countByEventType(ActivityEventType.COMMUNITY_JOINED);
        long postsCreated = activityEventRepository.countByEventType(ActivityEventType.POST_CREATED);
        long totalComm = commViews + commJoined + postsCreated;

        long newsViews = activityEventRepository.countByEventType(ActivityEventType.NEWS_VIEWED);
        long newsSaved = activityEventRepository.countByEventType(ActivityEventType.NEWS_SAVED);

        long aiConvs = activityEventRepository.countByEventType(ActivityEventType.AI_CONVERSATION_STARTED);
        long aiMsgs = activityEventRepository.countByEventType(ActivityEventType.AI_MESSAGE_SENT);
        long totalAi = aiConvs + aiMsgs;

        long recViews = activityEventRepository.countByEventType(ActivityEventType.RECOMMENDATION_VIEWED);
        long recClicks = activityEventRepository.countByEventType(ActivityEventType.RECOMMENDATION_CLICKED);

        // Build Conversion Funnels
        List<ActivityDtos.FunnelStage> oppFunnel = List.of(
                new ActivityDtos.FunnelStage("Viewed", oppViews, 100.0),
                new ActivityDtos.FunnelStage("Saved", oppSaved, oppViews > 0 ? (oppSaved * 100.0 / oppViews) : 0.0),
                new ActivityDtos.FunnelStage("Applied", oppApplied, oppViews > 0 ? (oppApplied * 100.0 / oppViews) : 0.0)
        );

        List<ActivityDtos.FunnelStage> recFunnel = List.of(
                new ActivityDtos.FunnelStage("Viewed", recViews, 100.0),
                new ActivityDtos.FunnelStage("Clicked", recClicks, recViews > 0 ? (recClicks * 100.0 / recViews) : 0.0),
                new ActivityDtos.FunnelStage("Applied", oppApplied, recViews > 0 ? (oppApplied * 100.0 / recViews) : 0.0)
        );

        List<ActivityDtos.FunnelStage> newsFunnel = List.of(
                new ActivityDtos.FunnelStage("Viewed", newsViews, 100.0),
                new ActivityDtos.FunnelStage("Saved", newsSaved, newsViews > 0 ? (newsSaved * 100.0 / newsViews) : 0.0)
        );

        List<ActivityDtos.FunnelStage> commFunnel = List.of(
                new ActivityDtos.FunnelStage("Viewed", commViews, 100.0),
                new ActivityDtos.FunnelStage("Joined", commJoined, commViews > 0 ? (commJoined * 100.0 / commViews) : 0.0),
                new ActivityDtos.FunnelStage("Posted", postsCreated, commViews > 0 ? (postsCreated * 100.0 / commViews) : 0.0)
        );

        return new ActivityDtos.ActivityAnalyticsView(
                dau,
                wau,
                mau,
                totalEvents,
                oppViews,
                oppApplied,
                totalComm,
                newsViews,
                totalAi,
                recClicks,
                oppFunnel,
                recFunnel,
                newsFunnel,
                commFunnel
        );
    }

    private String formatDefaultTitle(ActivityEventType eventType, ActivityEntityType entityType, Long entityId) {
        String base = eventType.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        if (entityId != null) {
            return base + " (" + entityType + " #" + entityId + ")";
        }
        return base;
    }

    private String sanitizeAndSerializeMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) return null;
        Map<String, Object> safe = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : metadata.entrySet()) {
            if (entry.getKey() != null) {
                String keyLower = entry.getKey().toLowerCase(Locale.ROOT);
                if (!SENSITIVE_KEYS.contains(keyLower)) {
                    safe.put(entry.getKey(), entry.getValue());
                }
            }
        }
        try {
            String json = objectMapper.writeValueAsString(safe);
            if (json.length() > 1000) {
                return json.substring(0, 997) + "...";
            }
            return json;
        } catch (Exception ex) {
            return null;
        }
    }
}

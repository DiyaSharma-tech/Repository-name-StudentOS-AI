package com.studentos.activity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityEventServiceTest {

    @Mock private ActivityEventRepository activityEventRepository;
    @Mock private ActivityService legacyActivityService;
    @Mock private UserRepository userRepository;

    private ActivityEventService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new ActivityEventService(
                activityEventRepository, legacyActivityService, userRepository, objectMapper
        );
    }

    @Test
    void testRecordServerEventSuccess() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(activityEventRepository.save(any(ActivityEvent.class))).thenAnswer(i -> i.getArgument(0));

        ActivityEvent event = service.recordServerEvent(
                1L,
                ActivityEventType.OPPORTUNITY_APPLIED,
                ActivityEntityType.OPPORTUNITY,
                101L,
                "Applied to Fullstack Intern",
                Map.of("company", "Google", "password", "secret123"),
                "127.0.0.1"
        );

        assertNotNull(event);
        assertEquals(ActivityEventType.OPPORTUNITY_APPLIED, event.getEventType());
        assertEquals(ActivityEntityType.OPPORTUNITY, event.getEntityType());
        assertEquals(101L, event.getEntityId());
        // Verify password removed from metadata
        assertFalse(event.getMetadata().contains("secret123"));
        assertTrue(event.getMetadata().contains("Google"));
        verify(legacyActivityService, times(1)).record(eq(1L), eq("OPPORTUNITY_APPLIED"), anyString(), eq(101L));
    }

    @Test
    void testRecordClientEventAllowed() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(activityEventRepository.save(any(ActivityEvent.class))).thenAnswer(i -> i.getArgument(0));

        ActivityDtos.ClientActivityRequest req = new ActivityDtos.ClientActivityRequest(
                ActivityEventType.OPPORTUNITY_VIEWED,
                ActivityEntityType.OPPORTUNITY,
                101L,
                "Viewed Fullstack Job",
                Collections.emptyMap()
        );

        ActivityEvent event = service.recordClientEvent(1L, req, "127.0.0.1");
        assertNotNull(event);
        assertEquals(ActivityEventType.OPPORTUNITY_VIEWED, event.getEventType());
    }

    @Test
    void testRecordClientEventForbiddenForServerOnlyType() {
        ActivityDtos.ClientActivityRequest req = new ActivityDtos.ClientActivityRequest(
                ActivityEventType.APPLICATION_CREATED,
                ActivityEntityType.APPLICATION,
                101L,
                "Attempted forge",
                Collections.emptyMap()
        );

        ApiException ex = assertThrows(ApiException.class, () -> service.recordClientEvent(1L, req, "127.0.0.1"));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
        assertTrue(ex.getMessage().contains("cannot be submitted directly by client"));
    }

    @Test
    void testAdminAnalyticsComputation() {
        when(activityEventRepository.countDistinctActiveUsersSince(any(LocalDateTime.class))).thenReturn(15L);
        when(activityEventRepository.count()).thenReturn(150L);
        when(activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_VIEWED)).thenReturn(100L);
        when(activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_SAVED)).thenReturn(40L);
        when(activityEventRepository.countByEventType(ActivityEventType.OPPORTUNITY_APPLIED)).thenReturn(20L);

        ActivityDtos.ActivityAnalyticsView analytics = service.getAdminAnalytics();
        assertNotNull(analytics);
        assertEquals(15L, analytics.dailyActiveUsers());
        assertEquals(150L, analytics.totalEvents());
        assertEquals(100L, analytics.opportunityViews());
        assertEquals(20L, analytics.applications());

        // Verify Opportunity Conversion Funnel
        assertEquals(3, analytics.opportunityFunnel().size());
        assertEquals(100.0, analytics.opportunityFunnel().get(0).conversionRate());
        assertEquals(40.0, analytics.opportunityFunnel().get(1).conversionRate());
        assertEquals(20.0, analytics.opportunityFunnel().get(2).conversionRate());
    }
}

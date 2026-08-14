package com.studentos.ai.controller;

import com.studentos.ai.dto.*;
import com.studentos.ai.entity.AIFeedback;
import com.studentos.ai.service.AIAssistantService;
import com.studentos.ai.service.AIToolService;
import com.studentos.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AIAssistantControllerTest {

    @Mock private AIAssistantService assistantService;
    @Mock private AIToolService toolService;

    private AIAssistantController controller;
    private UserPrincipal principal;

    @BeforeEach
    void setup() {
        controller = new AIAssistantController(assistantService, toolService);
        principal = new UserPrincipal(1L, "Student User", "student@test.com", "ROLE_STUDENT");
    }

    @Test
    void chatEndpointReturnsAssistantResponse() {
        AIAssistantChatRequest req = new AIAssistantChatRequest("Hello copilot", null, null);
        AIAssistantChatResponse resp = new AIAssistantChatResponse(
                10L, 100L, "ASSISTANT", "Hello! How can I guide you today?",
                "GENERAL", List.of(), List.of(), 50, 1000
        );

        when(assistantService.chat(1L, req)).thenReturn(resp);

        var apiRes = controller.chat(principal, req);
        assertNotNull(apiRes);
        assertTrue(apiRes.success());
        assertEquals("GENERAL", apiRes.data().intent());
        assertEquals("Hello! How can I guide you today?", apiRes.data().message());
    }

    @Test
    void listConversationsReturnsDTOs() {
        AIConversationDTO c = new AIConversationDTO(1L, "Career Plan", "CAREER", "Preview text", LocalDateTime.now());
        when(assistantService.getConversations(1L)).thenReturn(List.of(c));

        var apiRes = controller.conversations(principal);
        assertNotNull(apiRes);
        assertTrue(apiRes.success());
        assertEquals(1, apiRes.data().size());
    }

    @Test
    void submitFeedbackCallsService() {
        AIFeedbackRequest req = new AIFeedbackRequest(AIFeedback.Rating.THUMBS_UP, "Helpful answer");
        var apiRes = controller.submitFeedback(principal, 50L, req);

        assertTrue(apiRes.success());
        verify(assistantService).submitFeedback(1L, 50L, req);
    }

    @Test
    void confirmActionCallsToolService() {
        AIActionConfirmRequest req = new AIActionConfirmRequest("SAVE_OPPORTUNITY", Map.of("opportunityId", 20L));
        AIActionConfirmResponse resp = new AIActionConfirmResponse(true, "SAVE_OPPORTUNITY", "Saved", 20L);

        when(toolService.executeConsequentialAction(1L, "SAVE_OPPORTUNITY", Map.of("opportunityId", 20L))).thenReturn(resp);

        var apiRes = controller.confirmAction(principal, req);
        assertNotNull(apiRes);
        assertTrue(apiRes.success());
        assertTrue(apiRes.data().success());
    }
}

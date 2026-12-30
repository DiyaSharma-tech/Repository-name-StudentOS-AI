package com.studentos.ai.service;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.ai.context.StudentContextService;
import com.studentos.ai.dto.AIAssistantChatRequest;
import com.studentos.ai.dto.AIConversationDTO;
import com.studentos.ai.dto.AIAssistantChatResponse;
import com.studentos.ai.dto.AIFeedbackRequest;
import com.studentos.ai.entity.AIConversation;
import com.studentos.ai.entity.AIFeedback;
import com.studentos.ai.entity.AIMessage;
import com.studentos.ai.prompt.AIMentorPromptBuilder;
import com.studentos.ai.prompt.AIResponseValidator;
import com.studentos.ai.provider.AIProvider;
import com.studentos.ai.repository.AIConversationRepository;
import com.studentos.ai.repository.AIFeedbackRepository;
import com.studentos.ai.repository.AIMessageRepository;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.opportunity.entity.OpportunityApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AIAssistantServiceTest {

    @Mock private StudentContextService contextService;
    @Mock private AIIntentService intentService;
    @Mock private AIToolService toolService;
    @Mock private AIMentorPromptBuilder promptBuilder;
    @Mock private AIResponseValidator responseValidator;
    @Mock private AIProvider aiProvider;
    @Mock private AIConversationRepository conversationRepository;
    @Mock private AIMessageRepository messageRepository;
    @Mock private AIFeedbackRepository feedbackRepository;
    @Mock private AIUsageService usageService;

    private AIAssistantService assistantService;

    @BeforeEach
    void setup() {
        assistantService = new AIAssistantService(
                contextService, intentService, toolService, promptBuilder,
                responseValidator, aiProvider, conversationRepository,
                messageRepository, feedbackRepository, usageService, 4000
        );
    }

    @Test
    void listsConversationPreviewsWithOneBatchMessageQuery() {
        Long userId = 1L;
        AIConversation conversation = new AIConversation();
        conversation.setId(22L);
        conversation.setTitle("Career plan");
        conversation.setContextType(AIConversation.ContextType.CAREER);
        conversation.setUpdatedAt(LocalDateTime.now());
        when(conversationRepository.findByUserIdAndStatusOrderByUpdatedAtDesc(
                userId, AIConversation.Status.ACTIVE)).thenReturn(List.of(conversation));

        AIMessage latest = new AIMessage();
        latest.setId(101L);
        latest.setConversationId(22L);
        latest.setContent("Latest career guidance");
        when(messageRepository.findLatestMessagesByConversationIds(
                eq(List.of(22L)), eq(AIMessage.Role.SYSTEM))).thenReturn(List.of(latest));

        List<AIConversationDTO> result = assistantService.getConversations(userId);

        assertEquals(1, result.size());
        assertEquals("Latest career guidance", result.get(0).lastMessagePreview());
        verify(messageRepository).findLatestMessagesByConversationIds(
                eq(List.of(22L)), eq(AIMessage.Role.SYSTEM));
        verify(messageRepository, never()).findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(
                anyLong(), anyList());
    }

    @Test
    void answersApplicationCountFactDeterministicallyWithoutLlmCall() {
        Long userId = 1L;
        String query = "How many applications have I submitted?";

        when(usageService.canUse(userId)).thenReturn(true);
        when(intentService.detectIntent(eq(query), isNull())).thenReturn(AIIntentService.Intent.PLACEMENT);

        AIConversation conversation = new AIConversation();
        conversation.setId(10L);
        when(conversationRepository.save(any())).thenReturn(conversation);

        AIMessage userMsg = new AIMessage();
        userMsg.setId(100L);
        AIMessage assistantMsg = new AIMessage();
        assistantMsg.setId(101L);
        when(messageRepository.save(any())).thenReturn(userMsg).thenReturn(assistantMsg);

        OpportunityApplicationDTO appDto = new OpportunityApplicationDTO(
                1L, 10L, "Acme", "Role", OpportunityApplication.Status.APPLIED, LocalDateTime.now(), null, null, null, null, null, null, null, null, null, null, null
        );

        when(toolService.getApplications(userId)).thenReturn(List.of(appDto));

        AIAssistantChatResponse response = assistantService.chat(userId, new AIAssistantChatRequest(query, null, null));

        assertNotNull(response);
        assertTrue(response.message().contains("1"));
        assertEquals("PLACEMENT", response.intent());
    }

    @Test
    void chatSynthesizesWithLlmAndReturnsActions() {
        Long userId = 1L;
        String query = "What should I focus on for my upcoming backend interviews?";

        when(usageService.canUse(userId)).thenReturn(true);
        when(intentService.detectIntent(eq(query), isNull())).thenReturn(AIIntentService.Intent.CAREER);

        AIConversation conversation = new AIConversation();
        conversation.setId(10L);
        when(conversationRepository.save(any())).thenReturn(conversation);

        AIMessage userMsg = new AIMessage();
        userMsg.setId(100L);
        AIMessage assistantMsg = new AIMessage();
        assistantMsg.setId(101L);
        when(messageRepository.save(any())).thenReturn(userMsg).thenReturn(assistantMsg);

        StudentAIContext.ProfileInfo profile = new StudentAIContext.ProfileInfo(
                "Alice", "Backend Engineer", "Google", "IIT", "CSE", "CSE", 6, List.of("Java"), List.of(), List.of(), List.of()
        );
        StudentAIContext.ResumeInfo resume = new StudentAIContext.ResumeInfo(true, "ACTIVE", 80, 85, List.of(), List.of());
        StudentAIContext.CodingInfo coding = new StudentAIContext.CodingInfo(50, 60, 500, 3, 5, List.of());
        StudentAIContext.PlacementInfo placement = new StudentAIContext.PlacementInfo(true, 85, 80, 85, 90, 85, 80);

        StudentAIContext context = new StudentAIContext(
                profile, null, coding, null, resume, placement, null, List.of(), List.of()
        );

        when(contextService.build(userId)).thenReturn(context);
        when(promptBuilder.buildUserPrompt(any(), eq(query))).thenReturn("User prompt");
        when(aiProvider.generate(anyString(), anyString())).thenReturn("Focus on Concurrency, JPA Caching, and System Design.");
        when(responseValidator.parse(anyString())).thenReturn(new AIResponseValidator.ParsedReply(
                "Focus on Concurrency, JPA Caching, and System Design.", List.of(), "CAREER"
        ));

        AIAssistantChatResponse response = assistantService.chat(userId, new AIAssistantChatRequest(query, null, null));

        assertNotNull(response);
        assertTrue(response.message().contains("Concurrency"));
        assertEquals("CAREER", response.intent());
    }

    @Test
    void submitFeedbackSavesRating() {
        Long userId = 1L;
        Long msgId = 50L;

        AIMessage msg = new AIMessage();
        msg.setId(msgId);
        when(messageRepository.findById(msgId)).thenReturn(Optional.of(msg));
        when(feedbackRepository.findByMessageIdAndUserId(msgId, userId)).thenReturn(Optional.empty());

        assistantService.submitFeedback(userId, msgId, new AIFeedbackRequest(AIFeedback.Rating.THUMBS_UP, "Very accurate advice"));

        verify(feedbackRepository).save(argThat(f -> f.getRating() == AIFeedback.Rating.THUMBS_UP && "Very accurate advice".equals(f.getComment())));
    }
}

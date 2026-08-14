package com.studentos.ai.controller;

import com.studentos.ai.dto.AIConversationDetailDTO;
import com.studentos.ai.dto.AIConversationDTO;
import com.studentos.ai.dto.AICreateConversationRequest;
import com.studentos.ai.dto.AIMentorChatRequest;
import com.studentos.ai.dto.AIMentorChatResponse;
import com.studentos.ai.dto.AIMessageDTO;
import com.studentos.ai.dto.AIRecommendationDTO;
import com.studentos.ai.dto.AIUsageDTO;
import com.studentos.ai.dto.StudyPlanRequest;
import com.studentos.ai.dto.StudyPlanResponse;
import com.studentos.ai.entity.AIConversation;
import com.studentos.ai.entity.AIMessage;
import com.studentos.ai.provider.AIProvider;
import com.studentos.ai.repository.AIConversationRepository;
import com.studentos.ai.repository.AIMessageRepository;
import com.studentos.ai.service.AIMentorService;
import com.studentos.ai.service.AIRecommendationService;
import com.studentos.ai.service.AIUsageService;
import com.studentos.ai.service.StudyPlanService;
import com.studentos.common.ApiException;
import com.studentos.common.ApiResponse;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final int TITLE_MAX_LENGTH = 150;

    private final AIMentorService mentorService;
    private final AIRecommendationService recommendationService;
    private final StudyPlanService studyPlanService;
    private final AIUsageService usageService;
    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;
    private final AIProvider aiProvider;

    public AIController(AIMentorService mentorService,
                        AIRecommendationService recommendationService,
                        StudyPlanService studyPlanService,
                        AIUsageService usageService,
                        AIConversationRepository conversationRepository,
                        AIMessageRepository messageRepository,
                        AIProvider aiProvider) {
        this.mentorService = mentorService;
        this.recommendationService = recommendationService;
        this.studyPlanService = studyPlanService;
        this.usageService = usageService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.aiProvider = aiProvider;
    }

    @PostMapping("/mentor/chat")
    public ApiResponse<AIMentorChatResponse> chat(@AuthenticationPrincipal UserPrincipal principal,
                                                  @RequestBody AIMentorChatRequest request) {
        return ApiResponse.success(mentorService.sendMessage(principal.id(), request));
    }

    @PostMapping("/conversations")
    public ApiResponse<AIConversationDTO> createConversation(@AuthenticationPrincipal UserPrincipal principal,
                                                             @RequestBody AICreateConversationRequest request) {
        String title = request.title() == null || request.title().isBlank()
                ? "New Chat"
                : request.title().trim();
        if (title.length() > TITLE_MAX_LENGTH) {
            title = title.substring(0, TITLE_MAX_LENGTH);
        }
        AIConversation conversation = new AIConversation();
        conversation.setUserId(principal.id());
        conversation.setTitle(title);
        if (request.contextType() != null && !request.contextType().isBlank()) {
            try {
                conversation.setContextType(AIConversation.ContextType.valueOf(request.contextType().trim().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown context type: " + request.contextType());
            }
        }
        AIConversation saved = conversationRepository.save(conversation);
        return ApiResponse.success(new AIConversationDTO(saved.getId(), saved.getTitle(),
                saved.getContextType().name(), "", saved.getUpdatedAt()), "Conversation created");
    }

    @GetMapping("/mentor/usage")
    public ApiResponse<AIUsageDTO> usage(@AuthenticationPrincipal UserPrincipal principal) {
        int used = usageService.getUsageToday(principal.id());
        int limit = usageService.getDailyLimit();
        return ApiResponse.success(new AIUsageDTO(used, limit, Math.max(0, limit - used), aiProvider.isEnabled()));
    }

    @GetMapping("/conversations")
    public ApiResponse<List<AIConversationDTO>> conversations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(conversationRepository
                .findByUserIdOrderByUpdatedAtDesc(principal.id()).stream()
                .map(this::toConversationDTO)
                .toList());
    }

    @GetMapping("/conversations/{id}")
    public ApiResponse<AIConversationDetailDTO> conversation(@AuthenticationPrincipal UserPrincipal principal,
                                                             @PathVariable Long id) {
        AIConversation conversation = conversationRepository.findByIdAndUserId(id, principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        List<AIMessageDTO> messages = messageRepository
                .findByConversationIdAndRoleNotInOrderByCreatedAtAsc(id, List.of(AIMessage.Role.SYSTEM))
                .stream()
                .map(m -> new AIMessageDTO(m.getId(), m.getRole().name(), m.getContent(), m.getCreatedAt()))
                .toList();
        return ApiResponse.success(new AIConversationDetailDTO(
                conversation.getId(), conversation.getTitle(),
                conversation.getContextType().name(), messages));
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> deleteConversation(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PathVariable Long id) {
        AIConversation conversation = conversationRepository.findByIdAndUserId(id, principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("Conversation not found"));
        messageRepository.deleteAll(messageRepository.findByConversationIdOrderByCreatedAtAsc(id));
        conversationRepository.delete(conversation);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/study-plan")
    public ApiResponse<StudyPlanResponse> studyPlan(@AuthenticationPrincipal UserPrincipal principal,
                                                    @Valid @RequestBody StudyPlanRequest request) {
        return ApiResponse.success(studyPlanService.buildPlan(principal.id(), request));
    }

    @GetMapping("/mentor/recommendations")
    public ApiResponse<List<AIRecommendationDTO>> recommendations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(recommendationService.getRecommendations(principal.id()));
    }

    private AIConversationDTO toConversationDTO(AIConversation conversation) {
        List<AIMessage> messages = messageRepository
                .findTop20ByConversationIdAndRoleNotInOrderByCreatedAtDesc(
                        conversation.getId(), List.of(AIMessage.Role.SYSTEM));
        String preview = messages.isEmpty() ? "" : messages.get(0).getContent();
        if (preview.length() > 120) {
            preview = preview.substring(0, 120) + "...";
        }
        return new AIConversationDTO(conversation.getId(), conversation.getTitle(),
                conversation.getContextType().name(), preview, conversation.getUpdatedAt());
    }
}

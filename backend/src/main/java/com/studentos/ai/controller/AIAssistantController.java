package com.studentos.ai.controller;

import com.studentos.ai.dto.*;
import com.studentos.ai.service.AIAssistantService;
import com.studentos.ai.service.AIToolService;
import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai-assistant")
public class AIAssistantController {

    private final AIAssistantService assistantService;
    private final AIToolService toolService;

    public AIAssistantController(AIAssistantService assistantService, AIToolService toolService) {
        this.assistantService = assistantService;
        this.toolService = toolService;
    }

    @PostMapping("/chat")
    public ApiResponse<AIAssistantChatResponse> chat(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid AIAssistantChatRequest request) {
        return ApiResponse.success(assistantService.chat(principal.id(), request));
    }

    @GetMapping("/conversations")
    public ApiResponse<List<AIConversationDTO>> conversations(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(assistantService.getConversations(principal.id()));
    }

    @PostMapping("/conversations")
    public ApiResponse<AIConversationDTO> createConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid AICreateConversationRequest request) {
        return ApiResponse.success(assistantService.createConversation(principal.id(), request));
    }

    @GetMapping("/conversations/{id}")
    public ApiResponse<AIConversationDetailDTO> conversationDetail(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(assistantService.getConversationDetail(principal.id(), id));
    }

    @DeleteMapping("/conversations/{id}")
    public ApiResponse<Void> deleteConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        assistantService.deleteConversation(principal.id(), id);
        return ApiResponse.successMessage("Conversation deleted.");
    }

    @PostMapping("/conversations/{id}/archive")
    public ApiResponse<Void> archiveConversation(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        assistantService.archiveConversation(principal.id(), id);
        return ApiResponse.successMessage("Conversation archived.");
    }

    @PostMapping("/messages/{id}/feedback")
    public ApiResponse<Void> submitFeedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid AIFeedbackRequest request) {
        assistantService.submitFeedback(principal.id(), id, request);
        return ApiResponse.successMessage("Feedback submitted.");
    }

    @PostMapping("/actions/confirm")
    public ApiResponse<AIActionConfirmResponse> confirmAction(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid AIActionConfirmRequest request) {
        return ApiResponse.success(toolService.executeConsequentialAction(
                principal.id(), request.actionType(), request.payload()
        ));
    }
}

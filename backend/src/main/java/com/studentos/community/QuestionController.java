package com.studentos.community;

import com.studentos.common.ApiResponse;
import com.studentos.community.dto.AnswerDTO;
import com.studentos.community.dto.CreateAnswerRequest;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping
public class QuestionController {

    private final CommunityService communityService;

    public QuestionController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping("/api/questions/{id}/answers")
    public ApiResponse<List<AnswerDTO>> getAnswers(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        Long userId = (principal != null) ? principal.id() : null;
        return ApiResponse.success(communityService.getAnswers(userId, id));
    }

    @PostMapping("/api/questions/{id}/answers")
    public ApiResponse<AnswerDTO> createAnswer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreateAnswerRequest request) {
        return ApiResponse.success(communityService.createAnswer(principal.id(), id, request));
    }

    @PutMapping("/api/answers/{id}")
    public ApiResponse<AnswerDTO> editAnswer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestBody @Valid CreateAnswerRequest request) {
        return ApiResponse.success(communityService.editAnswer(principal.id(), id, request.content()));
    }

    @DeleteMapping("/api/answers/{id}")
    public ApiResponse<Void> deleteAnswer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        communityService.deleteAnswer(principal.id(), id);
        return ApiResponse.successMessage("Answer deleted.");
    }

    @PostMapping("/api/answers/{id}/accept")
    public ApiResponse<AnswerDTO> acceptAnswer(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ApiResponse.success(communityService.acceptAnswer(principal.id(), id));
    }
}

package com.studentos.recommendation;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<RecommendationDtos.UnifiedRecommendationResponse>> getUnified(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getUnifiedRecommendations(principal.id())));
    }

    @GetMapping("/daily")
    public ResponseEntity<ApiResponse<RecommendationDtos.DailyPlanView>> getDaily(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getDailyRecommendations(principal.id())));
    }

    @GetMapping("/weekly")
    public ResponseEntity<ApiResponse<RecommendationDtos.WeeklyPlanView>> getWeekly(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getWeeklyRecommendations(principal.id())));
    }

    @GetMapping("/opportunities")
    public ResponseEntity<ApiResponse<List<RecommendationDtos.RecommendationView>>> getOpportunities(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getOpportunityRecommendations(principal.id(), limit)));
    }

    @GetMapping("/news")
    public ResponseEntity<ApiResponse<List<RecommendationDtos.RecommendationView>>> getNews(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getNewsRecommendations(principal.id(), limit)));
    }

    @GetMapping("/communities")
    public ResponseEntity<ApiResponse<List<RecommendationDtos.RecommendationView>>> getCommunities(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getCommunityRecommendations(principal.id(), limit)));
    }

    @GetMapping("/skills")
    public ResponseEntity<ApiResponse<List<RecommendationDtos.RecommendationView>>> getSkills(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(recommendationService.getSkillRecommendations(principal.id())));
    }

    @PostMapping("/{id}/dismiss")
    public ResponseEntity<ApiResponse<Void>> dismiss(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        recommendationService.dismissRecommendation(principal.id(), id);
        return ResponseEntity.ok(ApiResponse.successMessage("Recommendation dismissed"));
    }

    @PostMapping("/{id}/feedback")
    public ResponseEntity<ApiResponse<Void>> feedback(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RecommendationDtos.RecommendationFeedbackRequest request) {
        recommendationService.recordFeedback(principal.id(), id, request.feedback(), request.comment());
        return ResponseEntity.ok(ApiResponse.successMessage("Feedback recorded"));
    }
}

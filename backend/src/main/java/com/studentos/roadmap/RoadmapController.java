package com.studentos.roadmap;

import com.studentos.common.ApiResponse;
import com.studentos.roadmap.dto.MilestoneCompletionResultDTO;
import com.studentos.roadmap.dto.MilestoneDetailDTO;
import com.studentos.roadmap.dto.RecommendedMilestoneDTO;
import com.studentos.roadmap.dto.RoadmapDTO;
import com.studentos.roadmap.dto.RoadmapProgressDTO;
import com.studentos.security.UserPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/roadmap")
public class RoadmapController {

    private final RoadmapService roadmapService;

    public RoadmapController(RoadmapService roadmapService) {
        this.roadmapService = roadmapService;
    }

    @GetMapping
    public ApiResponse<RoadmapDTO> getRoadmap(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(roadmapService.getActiveRoadmap(principal.id()));
    }

    @GetMapping("/progress")
    public ApiResponse<RoadmapProgressDTO> getProgress(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(roadmapService.getProgress(principal.id()));
    }

    @GetMapping("/recommendation")
    public ApiResponse<RecommendedMilestoneDTO> getRecommendation(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(roadmapService.getRecommendation(principal.id()));
    }

    @GetMapping("/milestones/{milestoneId}")
    public ApiResponse<MilestoneDetailDTO> getMilestone(@PathVariable Long milestoneId,
                                                        @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(roadmapService.getMilestone(principal.id(), milestoneId));
    }

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<RoadmapDTO>> generate(@AuthenticationPrincipal UserPrincipal principal) {
        RoadmapDTO roadmap = roadmapService.generate(principal.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(roadmap));
    }

    @PostMapping("/regenerate")
    public ResponseEntity<ApiResponse<RoadmapDTO>> regenerate(@AuthenticationPrincipal UserPrincipal principal) {
        RoadmapDTO roadmap = roadmapService.regenerate(principal.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(roadmap));
    }

    @PostMapping("/milestones/{milestoneId}/complete")
    public ApiResponse<MilestoneCompletionResultDTO> completeMilestone(@PathVariable Long milestoneId,
                                                                       @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(roadmapService.completeMilestone(principal.id(), milestoneId));
    }
}

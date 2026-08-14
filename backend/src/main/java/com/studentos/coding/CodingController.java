package com.studentos.coding;

import com.studentos.coding.dto.CodingArenaProgressDTO;
import com.studentos.coding.dto.LeaderboardDTO;
import com.studentos.coding.dto.PageResponse;
import com.studentos.coding.dto.ProblemDetailDTO;
import com.studentos.coding.dto.ProblemSummaryDTO;
import com.studentos.coding.dto.RecommendationDTO;
import com.studentos.coding.dto.RunRequestDTO;
import com.studentos.coding.dto.RunResultDTO;
import com.studentos.coding.dto.SubmissionDTO;
import com.studentos.coding.dto.SubmitResultDTO;
import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/coding")
public class CodingController {

    private final CodingService codingService;

    public CodingController(CodingService codingService) {
        this.codingService = codingService;
    }

    @GetMapping("/problems")
    public ApiResponse<PageResponse<ProblemSummaryDTO>> listProblems(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String search) {
        return ApiResponse.success(codingService.listProblems(principal.id(), page, size, difficulty, topic, search));
    }

    @GetMapping("/problems/{problemId}")
    public ApiResponse<ProblemDetailDTO> getProblem(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable Long problemId) {
        return ApiResponse.success(codingService.getProblem(principal.id(), problemId));
    }

    @PostMapping("/problems/{problemId}/run")
    public ApiResponse<RunResultDTO> run(@AuthenticationPrincipal UserPrincipal principal,
                                         @PathVariable Long problemId,
                                         @RequestBody RunRequestDTO request) {
        return ApiResponse.success(codingService.run(principal.id(), problemId, request));
    }

    @PostMapping("/problems/{problemId}/submit")
    public ApiResponse<SubmitResultDTO> submit(@AuthenticationPrincipal UserPrincipal principal,
                                               @PathVariable Long problemId,
                                               @RequestBody RunRequestDTO request) {
        return ApiResponse.success(codingService.submit(principal.id(), problemId, request));
    }

    @PostMapping("/problems/{problemId}/ai-assist")
    public ApiResponse<com.studentos.coding.dto.AICodingAssistResponseDTO> aiAssist(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long problemId,
            @RequestBody com.studentos.coding.dto.AICodingAssistRequestDTO request) {
        return ApiResponse.success(codingService.aiAssist(principal.id(), problemId, request));
    }

    @GetMapping("/submissions")
    public ApiResponse<PageResponse<SubmissionDTO>> listSubmissions(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long problemId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(codingService.listSubmissions(principal.id(), problemId, page, size));
    }

    @GetMapping("/submissions/{submissionId}")
    public ApiResponse<SubmissionDTO> getSubmission(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable Long submissionId) {
        return ApiResponse.success(codingService.getSubmission(principal.id(), submissionId));
    }

    @GetMapping("/progress")
    public ApiResponse<CodingArenaProgressDTO> getProgress(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(codingService.progress(principal.id()));
    }

    @GetMapping("/recommendations")
    public ApiResponse<List<RecommendationDTO>> getRecommendations(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(codingService.recommendations(principal.id()));
    }

    @GetMapping("/leaderboard")
    public ApiResponse<LeaderboardDTO> getLeaderboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(codingService.leaderboard(principal.id()));
    }
}

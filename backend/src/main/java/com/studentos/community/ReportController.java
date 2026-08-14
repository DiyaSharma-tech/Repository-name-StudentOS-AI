package com.studentos.community;

import com.studentos.common.ApiResponse;
import com.studentos.community.dto.ReportContentRequest;
import com.studentos.community.entity.Report;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final CommunityService communityService;

    public ReportController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @PostMapping
    public ApiResponse<Report> report(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody @Valid ReportContentRequest request) {
        return ApiResponse.success(communityService.reportContent(
                principal.id(), request.targetType(), request.targetId(), request.reason()
        ));
    }

    @GetMapping("/my")
    public ApiResponse<List<Report>> myReports(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(communityService.myReports(principal.id()));
    }
}

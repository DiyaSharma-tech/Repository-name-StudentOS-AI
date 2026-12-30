package com.studentos.competition;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/competitions")
public class CompetitionController {
    private final CompetitionService service;

    public CompetitionController(CompetitionService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<CompetitionDtos.EventCard>> discover(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @RequestParam(required = false) CompetitionEvent.EventType type,
                                                                 @RequestParam(required = false) String q) {
        return ApiResponse.success(service.discover(principal.id(), type, q));
    }

    @GetMapping("/mine")
    public ApiResponse<List<CompetitionDtos.EventCard>> mine(@AuthenticationPrincipal UserPrincipal principal,
                                                             @RequestParam(required = false) String bucket) {
        return ApiResponse.success(service.mine(principal.id(), bucket));
    }

    @GetMapping("/{id}")
    public ApiResponse<CompetitionDtos.EventDetail> detail(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.detail(principal.id(), id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PLACEMENT_ADMIN')")
    public ApiResponse<CompetitionDtos.EventCard> create(@Valid @RequestBody CompetitionDtos.EventRequest request) {
        return ApiResponse.success(service.createEvent(request));
    }

    @PostMapping("/{id}/problems")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'PLACEMENT_ADMIN')")
    public ApiResponse<CompetitionDtos.ProblemView> addProblem(@PathVariable Long id, @Valid @RequestBody CompetitionDtos.ProblemRequest request) {
        return ApiResponse.success(service.addProblem(id, request));
    }

    @PostMapping("/{id}/save")
    public ApiResponse<CompetitionDtos.EventCard> save(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.save(principal.id(), id));
    }

    @PostMapping("/{id}/join")
    public ApiResponse<CompetitionDtos.EventCard> join(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.join(principal.id(), id));
    }

    @PostMapping("/{id}/leave")
    public ApiResponse<Void> leave(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        service.leave(principal.id(), id);
        return ApiResponse.successMessage("Competition participation cancelled.");
    }

    @PostMapping("/{id}/teams")
    public ApiResponse<CompetitionDtos.TeamView> createTeam(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                            @Valid @RequestBody CompetitionDtos.TeamRequest request) {
        return ApiResponse.success(service.createTeam(principal.id(), id, request));
    }

    @PostMapping("/{id}/teams/{teamId}/invite")
    public ApiResponse<CompetitionDtos.InvitationView> invite(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                              @PathVariable Long teamId, @RequestBody CompetitionDtos.InviteRequest request) {
        return ApiResponse.success(service.invite(principal.id(), id, teamId, request));
    }

    @PostMapping("/{id}/teams/{teamId}/invitations/{invitationId}/cancel")
    public ApiResponse<CompetitionDtos.InvitationView> cancelInvite(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                    @PathVariable Long teamId, @PathVariable Long invitationId) {
        return ApiResponse.success(service.cancelInvite(principal.id(), id, teamId, invitationId));
    }

    @PostMapping("/invitations/{invitationId}/accept")
    public ApiResponse<CompetitionDtos.TeamView> accept(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long invitationId) {
        return ApiResponse.success(service.respondToInvite(principal.id(), invitationId, true));
    }

    @PostMapping("/invitations/{invitationId}/reject")
    public ApiResponse<CompetitionDtos.TeamView> reject(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long invitationId) {
        return ApiResponse.success(service.respondToInvite(principal.id(), invitationId, false));
    }

    @PostMapping("/{id}/problems/{problemId}/select")
    public ApiResponse<CompetitionDtos.ProblemView> selectProblem(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                  @PathVariable Long problemId) {
        return ApiResponse.success(service.selectProblem(principal.id(), id, problemId));
    }

    @PostMapping("/{id}/workspace")
    public ApiResponse<com.studentos.portfolio.PortfolioDtos.ProjectView> workspace(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                                    @RequestBody(required = false) CompetitionDtos.WorkspaceCreateRequest request) {
        return ApiResponse.success(service.createWorkspace(principal.id(), id, request));
    }

    @GetMapping("/{id}/readiness")
    public ApiResponse<CompetitionDtos.ReadinessView> readiness(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return ApiResponse.success(service.readiness(principal.id(), id));
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<CompetitionDtos.SubmissionView> submit(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                              @RequestBody CompetitionDtos.SubmissionRequest request) {
        return ApiResponse.success(service.submit(principal.id(), id, request));
    }

    @PostMapping("/{id}/ai")
    public ApiResponse<CompetitionDtos.AiResponse> ai(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                      @RequestBody(required = false) CompetitionDtos.AiRequest request) {
        return ApiResponse.success(service.aiCoach(principal.id(), id, request));
    }

    @GetMapping("/{id}/ideas")
    public ApiResponse<CompetitionDtos.IdeasResponse> ideas(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                            @RequestParam(required = false) Long problemId) {
        return ApiResponse.success(service.ideas(principal.id(), id, problemId));
    }

    @PostMapping("/{id}/mvp/tasks/accept")
    public ApiResponse<List<com.studentos.portfolio.PortfolioDtos.TaskView>> acceptMvp(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id,
                                                                                       @RequestBody(required = false) CompetitionDtos.AcceptMvpRequest request) {
        return ApiResponse.success(service.acceptMvp(principal.id(), id, request));
    }
}

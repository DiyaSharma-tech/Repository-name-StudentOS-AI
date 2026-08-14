package com.studentos.academic;

import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/academic")
public class AcademicController {
    private final AcademicService service;

    public AcademicController(AcademicService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public ApiResponse<AcademicDtos.DashboardView> dashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.dashboard(principal.id()));
    }

    @GetMapping("/semesters")
    public ApiResponse<List<AcademicDtos.SemesterView>> semesters(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.semesters(principal.id()));
    }

    @PostMapping("/semesters")
    public ApiResponse<AcademicDtos.SemesterView> createSemester(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @Valid @RequestBody AcademicDtos.SemesterRequest request) {
        return ApiResponse.success(service.createSemester(principal.id(), request), "Semester created");
    }

    @PostMapping("/subjects")
    public ApiResponse<AcademicDtos.SubjectView> createSubject(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody AcademicDtos.SubjectRequest request) {
        return ApiResponse.success(service.createSubject(principal.id(), request), "Subject created");
    }

    @GetMapping("/subjects/{id}")
    public ApiResponse<AcademicDtos.SubjectDetailView> subject(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable Long id) {
        return ApiResponse.success(service.subjectDetail(principal.id(), id));
    }

    @PostMapping("/topics")
    public ApiResponse<AcademicDtos.TopicView> createTopic(@AuthenticationPrincipal UserPrincipal principal,
                                                           @Valid @RequestBody AcademicDtos.TopicRequest request) {
        return ApiResponse.success(service.createTopic(principal.id(), request), "Topic created");
    }

    @PostMapping("/attendance")
    public ApiResponse<AcademicDtos.AttendanceView> attendance(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody AcademicDtos.AttendanceRequest request) {
        return ApiResponse.success(service.recordAttendance(principal.id(), request), "Attendance recorded");
    }

    @PostMapping("/assessments")
    public ApiResponse<AcademicDtos.AssessmentView> assessment(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody AcademicDtos.AssessmentRequest request) {
        return ApiResponse.success(service.createAssessment(principal.id(), request), "Assessment recorded");
    }

    @PostMapping("/assignments")
    public ApiResponse<AcademicDtos.AssignmentView> assignment(@AuthenticationPrincipal UserPrincipal principal,
                                                               @Valid @RequestBody AcademicDtos.AssignmentRequest request) {
        return ApiResponse.success(service.createAssignment(principal.id(), request), "Assignment created");
    }

    @PatchMapping("/assignments/{id}")
    public ApiResponse<AcademicDtos.AssignmentView> patchAssignment(@AuthenticationPrincipal UserPrincipal principal,
                                                                    @PathVariable Long id,
                                                                    @Valid @RequestBody AcademicDtos.AssignmentPatchRequest request) {
        return ApiResponse.success(service.patchAssignment(principal.id(), id, request));
    }

    @PostMapping("/exams")
    public ApiResponse<AcademicDtos.ExamView> exam(@AuthenticationPrincipal UserPrincipal principal,
                                                   @Valid @RequestBody AcademicDtos.ExamRequest request) {
        return ApiResponse.success(service.createExam(principal.id(), request), "Exam created");
    }

    @GetMapping("/analytics")
    public ApiResponse<AcademicDtos.AnalyticsView> analytics(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.dashboard(principal.id()).analytics());
    }

    @GetMapping("/risks")
    public ApiResponse<List<AcademicDtos.RiskView>> risks(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.dashboard(principal.id()).risks());
    }

    @GetMapping("/calendar")
    public ApiResponse<List<AcademicDtos.AcademicCalendarItem>> calendar(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(service.calendar(principal.id()));
    }

    @PostMapping("/ai/analyze")
    public ApiResponse<AcademicDtos.AiResponse> ask(@AuthenticationPrincipal UserPrincipal principal,
                                                    @Valid @RequestBody AcademicDtos.AiAskRequest request) {
        return ApiResponse.success(service.ask(principal.id(), request));
    }

    @PostMapping("/ai/study-plan")
    public ApiResponse<List<AcademicDtos.RecommendationView>> studyPlan(@AuthenticationPrincipal UserPrincipal principal,
                                                                        @Valid @RequestBody AcademicDtos.StudyPlanRequest request) {
        return ApiResponse.success(service.studyPlan(principal.id(), request));
    }

    @PostMapping("/ai/study-plan/accept")
    public ApiResponse<AcademicDtos.RecommendationView> acceptStudyPlan(@AuthenticationPrincipal UserPrincipal principal,
                                                                        @Valid @RequestBody AcademicDtos.AcceptStudyPlanRequest request) {
        return ApiResponse.success(service.acceptStudyPlan(principal.id(), request), "Academic study task scheduled");
    }

    @PostMapping("/import/preview")
    public ApiResponse<AcademicDtos.ImportPreview> importPreview(@AuthenticationPrincipal UserPrincipal principal,
                                                                 @RequestBody AcademicDtos.ImportRequest request) {
        return ApiResponse.success(service.previewImport(principal.id(), request));
    }

    @PostMapping("/import/confirm")
    public ApiResponse<AcademicDtos.ImportResult> importConfirm(@AuthenticationPrincipal UserPrincipal principal,
                                                                @RequestBody AcademicDtos.ImportRequest request) {
        return ApiResponse.success(service.confirmImport(principal.id(), request));
    }
}

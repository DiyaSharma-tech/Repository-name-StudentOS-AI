package com.studentos.classroom;

import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.classroom.dto.RecommendedTopicDTO;
import com.studentos.classroom.dto.SubjectDetailDTO;
import com.studentos.classroom.dto.SubjectSummaryDTO;
import com.studentos.classroom.dto.TopicCompletionResultDTO;
import com.studentos.classroom.dto.TopicDetailDTO;
import com.studentos.common.ApiResponse;
import com.studentos.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/classroom")
public class ClassroomController {

    private final ClassroomService classroomService;
    private final ProgressService progressService;
    private final ClassroomRecommendationService recommendationService;

    public ClassroomController(ClassroomService classroomService,
                               ProgressService progressService,
                               ClassroomRecommendationService recommendationService) {
        this.classroomService = classroomService;
        this.progressService = progressService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/subjects")
    public ApiResponse<List<SubjectSummaryDTO>> getSubjects(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(classroomService.getSubjects(principal.id()));
    }

    @GetMapping("/subjects/{subjectId}")
    public ApiResponse<SubjectDetailDTO> getSubject(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable Long subjectId) {
        return ApiResponse.success(classroomService.getSubject(principal.id(), subjectId));
    }

    @GetMapping("/topics/{topicId}")
    public ApiResponse<TopicDetailDTO> getTopic(@AuthenticationPrincipal UserPrincipal principal,
                                                @PathVariable Long topicId) {
        return ApiResponse.success(classroomService.getTopic(principal.id(), topicId));
    }

    @PostMapping("/topics/{topicId}/complete")
    public ApiResponse<TopicCompletionResultDTO> completeTopic(@AuthenticationPrincipal UserPrincipal principal,
                                                               @PathVariable Long topicId) {
        return ApiResponse.success(progressService.completeTopic(principal.id(), topicId));
    }

    @GetMapping("/progress")
    public ApiResponse<ClassroomProgressDTO> getProgress(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(progressService.getOverallProgress(principal.id()));
    }

    @GetMapping("/recommendation")
    public ApiResponse<RecommendedTopicDTO> getRecommendation(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.success(recommendationService.getNextRecommendedTopic(principal.id()));
    }
}

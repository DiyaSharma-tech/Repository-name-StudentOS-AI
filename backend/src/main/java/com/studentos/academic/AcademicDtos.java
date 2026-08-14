package com.studentos.academic;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class AcademicDtos {
    private AcademicDtos() {}

    public enum AttendanceStatus { SAFE, WARNING, CRITICAL, UNKNOWN }
    public enum PerformanceState { STRONG, STABLE, NEEDS_ATTENTION, CRITICAL, INSUFFICIENT_DATA }
    public enum WorkloadStatus { LOW, MODERATE, HIGH, VERY_HIGH }
    public enum RiskType { LOW_ATTENDANCE, LOW_MARKS, MISSED_ASSIGNMENTS, EXAM_APPROACHING, SYLLABUS_BEHIND, HIGH_WORKLOAD }

    public record SemesterRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 40) String academicYear,
            LocalDate startDate,
            LocalDate endDate,
            AcademicSemester.Status status,
            @Min(1) @Max(100) Integer attendanceThreshold,
            @Size(max = 80) String gradeMethod) {}

    public record SubjectRequest(
            @NotNull Long semesterId,
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 160) String name,
            @Min(0) @Max(30) Integer credits,
            @Size(max = 160) String faculty,
            @Size(max = 2000) String description,
            AcademicSubject.Status status,
            @Size(max = 10) String grade,
            @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal gradePoint,
            Long classroomSubjectId) {}

    public record TopicRequest(
            @NotNull Long subjectId,
            @Size(max = 120) String unitName,
            @NotBlank @Size(max = 180) String title,
            Long parentTopicId,
            AcademicTopic.Status status,
            @Size(max = 1000) String evidence,
            Integer displayOrder) {}

    public record AttendanceRequest(
            @NotNull Long subjectId,
            @NotNull @Min(0) Integer classesHeld,
            @NotNull @Min(0) Integer classesAttended,
            @Min(0) Integer classesMissed,
            @Min(0) Integer upcomingClasses,
            @Min(1) @Max(100) Integer thresholdOverride) {}

    public record AssessmentRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 160) String name,
            AcademicAssessment.Type type,
            @NotNull @DecimalMin(value = "0.01") BigDecimal maxMarks,
            @NotNull @DecimalMin(value = "0.0") BigDecimal obtainedMarks,
            @DecimalMin(value = "0.0") @DecimalMax(value = "100.0") BigDecimal weight,
            LocalDate date,
            Long topicId) {}

    public record AssignmentRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 180) String title,
            @Size(max = 2000) String description,
            LocalDate deadline,
            AcademicAssignment.Priority priority,
            AcademicAssignment.Status status,
            @Size(max = 80) String submissionStatus,
            @Min(5) @Max(600) Integer estimatedMinutes) {}

    public record AssignmentPatchRequest(
            AcademicAssignment.Status status,
            AcademicAssignment.Priority priority,
            LocalDate deadline,
            @Min(5) @Max(600) Integer estimatedMinutes) {}

    public record ExamRequest(
            @NotNull Long subjectId,
            @NotBlank @Size(max = 180) String name,
            AcademicExam.Type type,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            @Size(max = 160) String location,
            @Size(max = 4000) String syllabus,
            AcademicExam.Status status) {}

    public record AiAskRequest(@NotBlank @Size(max = 700) String question) {}
    public record StudyPlanRequest(Long subjectId, Long topicId, Integer durationMinutes, String mode) {}
    public record AcceptStudyPlanRequest(@NotBlank String recommendationId, LocalDate targetDate, Integer durationMinutes, String title) {}

    public record ImportRequest(List<SemesterRequest> semesters, List<SubjectRequest> subjects,
                                List<TopicRequest> topics, List<AttendanceRequest> attendance,
                                List<AssessmentRequest> assessments, List<AssignmentRequest> assignments,
                                List<ExamRequest> exams) {}

    public record ImportPreview(int validRows, int invalidRows, List<String> errors, boolean confirmationRequired) {}
    public record ImportResult(int createdRecords, List<String> messages) {}

    public record SemesterView(Long id, String name, String academicYear, LocalDate startDate, LocalDate endDate,
                               AcademicSemester.Status status, Integer attendanceThreshold, String gradeMethod) {}
    public record SubjectView(Long id, Long semesterId, String code, String name, Integer credits, String faculty,
                              AcademicSubject.Status status, String grade, BigDecimal gradePoint,
                              Integer attendancePercent, Integer performancePercent, Integer syllabusPercent,
                              PerformanceState performanceState, AttendanceStatus attendanceStatus, String risk) {}
    public record TopicView(Long id, Long subjectId, String unitName, String title, Long parentTopicId,
                            AcademicTopic.Status status, String evidence, Integer displayOrder) {}
    public record AttendanceView(Integer attended, Integer held, Integer missed, Integer percent,
                                 Integer threshold, AttendanceStatus status, ProjectionView projection) {}
    public record ProjectionView(Integer upcomingClasses, Integer ifAttendAll, Integer ifMissTwo,
                                 String formula, String message) {}
    public record AssessmentView(Long id, String name, AcademicAssessment.Type type, BigDecimal maxMarks,
                                 BigDecimal obtainedMarks, BigDecimal weight, LocalDate date, Integer percent) {}
    public record AssignmentView(Long id, Long subjectId, String title, LocalDate deadline,
                                 AcademicAssignment.Priority priority, AcademicAssignment.Status status,
                                 String deadlineLabel, Integer estimatedMinutes) {}
    public record ExamView(Long id, Long subjectId, String name, AcademicExam.Type type, LocalDate date,
                           LocalTime startTime, LocalTime endTime, String location, String countdown) {}
    public record RiskView(RiskType type, String title, String detail, String subjectCode, String severity) {}
    public record RecommendationView(String id, Long subjectId, Long topicId, String subject, String topic,
                                     Integer durationMinutes, AcademicAssignment.Priority priority, String reason,
                                     String actionUrl) {}
    public record AnalyticsView(Integer overallPerformance, PerformanceState state, Integer gpa, Integer cgpa,
                                String gpaFormula, List<String> weakSubjects, List<String> weakTopics,
                                WorkloadStatus workloadStatus, String workloadFormula, List<String> careerConnections) {}
    public record DashboardView(SemesterView semester, List<SubjectView> subjects, List<AssignmentView> assignments,
                                List<ExamView> exams, List<RiskView> risks, List<RecommendationView> recommendations,
                                AnalyticsView analytics, List<String> emptyStates) {}
    public record SubjectDetailView(SubjectView subject, AttendanceView attendance, List<AssessmentView> assessments,
                                    List<AssignmentView> assignments, List<ExamView> exams, List<TopicView> topics,
                                    List<String> insights) {}
    public record AiResponse(String answer, boolean aiAvailable, List<RecommendationView> recommendations) {}
    public record AcademicCalendarItem(String type, String title, LocalDate date, String detail, String actionUrl) {}
}

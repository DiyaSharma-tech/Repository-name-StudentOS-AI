package com.studentos.academic;

import com.studentos.common.ApiException;
import com.studentos.studyplan.StudyTaskRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AcademicServiceTest {
    @Autowired AcademicService service;
    @Autowired StudyTaskRepository studyTaskRepository;

    private final Long userId = 41001L;

    @Test
    void semesterSubjectAttendanceAndMarksDriveDashboard() {
        var semester = service.createSemester(userId, new AcademicDtos.SemesterRequest(
                "Semester 5", "2026-27", LocalDate.now().minusDays(10), LocalDate.now().plusMonths(4),
                AcademicSemester.Status.ACTIVE, 75, "10 point GPA"));
        var subject = service.createSubject(userId, new AcademicDtos.SubjectRequest(
                semester.id(), "MAT301", "Engineering Mathematics III", 4, null, null,
                AcademicSubject.Status.ACTIVE, "A", BigDecimal.valueOf(9), null));

        var attendance = service.recordAttendance(userId, new AcademicDtos.AttendanceRequest(
                subject.id(), 50, 41, null, 10, null));
        assertEquals(82, attendance.percent());
        assertEquals(AcademicDtos.AttendanceStatus.SAFE, attendance.status());
        assertEquals(85, attendance.projection().ifAttendAll());

        var assessment = service.createAssessment(userId, new AcademicDtos.AssessmentRequest(
                subject.id(), "Midterm", AcademicAssessment.Type.MIDTERM,
                BigDecimal.valueOf(100), BigDecimal.valueOf(82), null, LocalDate.now(), null));
        assertEquals(82, assessment.percent());

        var dashboard = service.dashboard(userId);
        assertEquals("Semester 5", dashboard.semester().name());
        assertEquals(82, dashboard.subjects().get(0).performancePercent());
        assertEquals(9, dashboard.analytics().gpa());
    }

    @Test
    void attendanceHeldZeroDoesNotDivideAndNoThresholdIsUnknown() {
        var semester = service.createSemester(userId + 1, new AcademicDtos.SemesterRequest(
                "Semester 1", "2026-27", null, null, AcademicSemester.Status.ACTIVE, null, null));
        var subject = service.createSubject(userId + 1, new AcademicDtos.SubjectRequest(
                semester.id(), "PHY101", "Physics", 3, null, null, null, null, null, null));

        var attendance = service.recordAttendance(userId + 1, new AcademicDtos.AttendanceRequest(subject.id(), 0, 0, null, null, null));
        assertNull(attendance.percent());
        assertEquals(AcademicDtos.AttendanceStatus.UNKNOWN, attendance.status());
        assertTrue(service.dashboard(userId + 1).risks().stream().noneMatch(r -> r.type() == AcademicDtos.RiskType.LOW_ATTENDANCE));
    }

    @Test
    void invalidMarksAreRejected() {
        var semester = service.createSemester(userId + 2, new AcademicDtos.SemesterRequest("Semester 2", "2026-27", null, null, AcademicSemester.Status.ACTIVE, null, null));
        var subject = service.createSubject(userId + 2, new AcademicDtos.SubjectRequest(semester.id(), "DBMS", "Database Systems", 4, null, null, null, null, null, null));
        assertThrows(ApiException.class, () -> service.createAssessment(userId + 2, new AcademicDtos.AssessmentRequest(
                subject.id(), "Quiz", AcademicAssessment.Type.QUIZ, BigDecimal.valueOf(100), BigDecimal.valueOf(110), null, null, null)));
    }

    @Test
    void overdueAndCompletedAssignmentsAreHandledCorrectly() {
        var semester = service.createSemester(userId + 3, new AcademicDtos.SemesterRequest("Semester 3", "2026-27", null, null, AcademicSemester.Status.ACTIVE, null, null));
        var subject = service.createSubject(userId + 3, new AcademicDtos.SubjectRequest(semester.id(), "OS", "Operating Systems", 4, null, null, null, null, null, null));
        var overdue = service.createAssignment(userId + 3, new AcademicDtos.AssignmentRequest(subject.id(), "OS Lab", null, LocalDate.now().minusDays(1), AcademicAssignment.Priority.HIGH, AcademicAssignment.Status.TODO, null, 90));
        assertEquals(AcademicAssignment.Status.OVERDUE, overdue.status());

        var done = service.createAssignment(userId + 3, new AcademicDtos.AssignmentRequest(subject.id(), "Completed Lab", null, LocalDate.now().minusDays(1), AcademicAssignment.Priority.HIGH, AcademicAssignment.Status.COMPLETED, null, 90));
        assertEquals(AcademicAssignment.Status.COMPLETED, done.status());
        assertEquals("Completed", done.deadlineLabel());
    }

    @Test
    void topicsExamsAiFallbackImportAndStudyPlanAcceptanceWork() {
        var semester = service.createSemester(userId + 4, new AcademicDtos.SemesterRequest("Semester 4", "2026-27", null, null, AcademicSemester.Status.ACTIVE, 75, null));
        var subject = service.createSubject(userId + 4, new AcademicDtos.SubjectRequest(semester.id(), "CN", "Computer Networks", 4, null, null, null, null, null, null));
        for (int i = 1; i <= 10; i++) {
            service.createTopic(userId + 4, new AcademicDtos.TopicRequest(subject.id(), "Unit 1", "Topic " + i, null, i <= 7 ? AcademicTopic.Status.MASTERED : AcademicTopic.Status.LEARNING, "Manual evidence", i));
        }
        service.createExam(userId + 4, new AcademicDtos.ExamRequest(subject.id(), "CN Midterm", AcademicExam.Type.MIDTERM, LocalDate.now().plusDays(5), null, null, null, "Units 1-3", AcademicExam.Status.SCHEDULED));
        service.createAssessment(userId + 4, new AcademicDtos.AssessmentRequest(subject.id(), "Quiz", AcademicAssessment.Type.QUIZ, BigDecimal.valueOf(100), BigDecimal.valueOf(45), null, LocalDate.now(), null));

        var dashboard = service.dashboard(userId + 4);
        assertEquals(70, dashboard.subjects().get(0).syllabusPercent());
        assertEquals("5 days", dashboard.exams().get(0).countdown());
        assertFalse(dashboard.recommendations().isEmpty());

        var ai = service.ask(userId + 4, new AcademicDtos.AiAskRequest("How am I doing?"));
        assertFalse(ai.answer().isBlank());

        service.acceptStudyPlan(userId + 4, new AcademicDtos.AcceptStudyPlanRequest(dashboard.recommendations().get(0).id(), LocalDate.now(), 45, null));
        assertFalse(studyTaskRepository.findByUserIdAndTargetDateOrderByPriorityDescIdAsc(userId + 4, LocalDate.now()).isEmpty());

        var preview = service.previewImport(userId + 4, new AcademicDtos.ImportRequest(null, null, null, null,
                List.of(new AcademicDtos.AssessmentRequest(subject.id(), "Bad", AcademicAssessment.Type.QUIZ, BigDecimal.valueOf(100), BigDecimal.valueOf(120), null, null, null)),
                null, null));
        assertEquals(1, preview.invalidRows());
    }
}

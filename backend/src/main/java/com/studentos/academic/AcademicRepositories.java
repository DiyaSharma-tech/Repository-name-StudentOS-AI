package com.studentos.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface AcademicSemesterRepository extends JpaRepository<AcademicSemester, Long> {
    List<AcademicSemester> findByUserIdOrderByStartDateDescIdDesc(Long userId);
    Optional<AcademicSemester> findFirstByUserIdAndStatusOrderByStartDateDescIdDesc(Long userId, AcademicSemester.Status status);
    Optional<AcademicSemester> findByIdAndUserId(Long id, Long userId);
}

interface AcademicSubjectRepository extends JpaRepository<AcademicSubject, Long> {
    List<AcademicSubject> findBySemesterIdOrderByCodeAscIdAsc(Long semesterId);
    Optional<AcademicSubject> findByIdAndSemesterId(Long id, Long semesterId);
    Optional<AcademicSubject> findBySemesterIdAndCodeIgnoreCase(Long semesterId, String code);
}

interface AcademicTopicRepository extends JpaRepository<AcademicTopic, Long> {
    List<AcademicTopic> findBySubjectIdOrderByDisplayOrderAscIdAsc(Long subjectId);
    Optional<AcademicTopic> findByIdAndSubjectId(Long id, Long subjectId);
    long countBySubjectId(Long subjectId);
    long countBySubjectIdAndStatus(Long subjectId, AcademicTopic.Status status);
}

interface AcademicAttendanceRepository extends JpaRepository<AcademicAttendance, Long> {
    Optional<AcademicAttendance> findBySubjectId(Long subjectId);
}

interface AcademicAssessmentRepository extends JpaRepository<AcademicAssessment, Long> {
    List<AcademicAssessment> findBySubjectIdOrderByDateAscIdAsc(Long subjectId);
}

interface AcademicAssignmentRepository extends JpaRepository<AcademicAssignment, Long> {
    List<AcademicAssignment> findBySubjectIdOrderByDeadlineAscIdAsc(Long subjectId);
    Optional<AcademicAssignment> findByIdAndSubjectId(Long id, Long subjectId);
    List<AcademicAssignment> findBySubjectIdInAndDeadlineBetweenOrderByDeadlineAsc(List<Long> subjectIds, LocalDate start, LocalDate end);
}

interface AcademicExamRepository extends JpaRepository<AcademicExam, Long> {
    List<AcademicExam> findBySubjectIdOrderByDateAscIdAsc(Long subjectId);
    List<AcademicExam> findBySubjectIdInAndDateBetweenOrderByDateAsc(List<Long> subjectIds, LocalDate start, LocalDate end);
}

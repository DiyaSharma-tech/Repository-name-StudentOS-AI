package com.studentos.academic;

import com.studentos.ai.provider.AIProvider;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.notification.NotificationPriority;
import com.studentos.notification.NotificationService;
import com.studentos.notification.NotificationType;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.studyplan.StudyPlan;
import com.studentos.studyplan.StudyPlanRepository;
import com.studentos.studyplan.StudyTask;
import com.studentos.studyplan.StudyTaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AcademicService {
    private final AcademicSemesterRepository semesterRepository;
    private final AcademicSubjectRepository subjectRepository;
    private final AcademicTopicRepository topicRepository;
    private final AcademicAttendanceRepository attendanceRepository;
    private final AcademicAssessmentRepository assessmentRepository;
    private final AcademicAssignmentRepository assignmentRepository;
    private final AcademicExamRepository examRepository;
    private final StudyPlanRepository studyPlanRepository;
    private final StudyTaskRepository studyTaskRepository;
    private final ProfileRepository profileRepository;
    private final NotificationService notificationService;
    private final AIProvider aiProvider;

    @Autowired
    public AcademicService(AcademicSemesterRepository semesterRepository,
                           AcademicSubjectRepository subjectRepository,
                           AcademicTopicRepository topicRepository,
                           AcademicAttendanceRepository attendanceRepository,
                           AcademicAssessmentRepository assessmentRepository,
                           AcademicAssignmentRepository assignmentRepository,
                           AcademicExamRepository examRepository,
                           StudyPlanRepository studyPlanRepository,
                           StudyTaskRepository studyTaskRepository,
                           ProfileRepository profileRepository,
                           NotificationService notificationService,
                           @Autowired(required = false) AIProvider aiProvider) {
        this.semesterRepository = semesterRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.attendanceRepository = attendanceRepository;
        this.assessmentRepository = assessmentRepository;
        this.assignmentRepository = assignmentRepository;
        this.examRepository = examRepository;
        this.studyPlanRepository = studyPlanRepository;
        this.studyTaskRepository = studyTaskRepository;
        this.profileRepository = profileRepository;
        this.notificationService = notificationService;
        this.aiProvider = aiProvider;
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.SemesterView> semesters(Long userId) {
        return semesterRepository.findByUserIdOrderByStartDateDescIdDesc(userId).stream().map(this::semesterView).toList();
    }

    @Transactional
    public AcademicDtos.SemesterView createSemester(Long userId, AcademicDtos.SemesterRequest request) {
        validateDates(request.startDate(), request.endDate());
        AcademicSemester s = new AcademicSemester();
        s.setUserId(userId);
        s.setName(clean(request.name(), 120));
        s.setAcademicYear(clean(request.academicYear(), 40));
        s.setStartDate(request.startDate());
        s.setEndDate(request.endDate());
        s.setStatus(request.status() == null ? AcademicSemester.Status.ACTIVE : request.status());
        s.setAttendanceThreshold(request.attendanceThreshold());
        s.setGradeMethod(clean(request.gradeMethod(), 80));
        return semesterView(semesterRepository.save(s));
    }

    @Transactional
    public AcademicDtos.SubjectView createSubject(Long userId, AcademicDtos.SubjectRequest request) {
        AcademicSemester semester = ownedSemester(userId, request.semesterId());
        subjectRepository.findBySemesterIdAndCodeIgnoreCase(semester.getId(), request.code().trim())
                .ifPresent(existing -> { throw new ApiException(HttpStatus.CONFLICT, "Subject code already exists in this semester."); });
        AcademicSubject s = new AcademicSubject();
        s.setSemesterId(semester.getId());
        s.setCode(clean(request.code(), 40).toUpperCase(Locale.ROOT));
        s.setName(clean(request.name(), 160));
        s.setCredits(request.credits() == null ? 0 : request.credits());
        s.setFaculty(clean(request.faculty(), 160));
        s.setDescription(clean(request.description(), 2000));
        s.setStatus(request.status() == null ? AcademicSubject.Status.ACTIVE : request.status());
        s.setGrade(clean(request.grade(), 10));
        s.setGradePoint(request.gradePoint());
        s.setClassroomSubjectId(request.classroomSubjectId());
        s = subjectRepository.save(s);
        return subjectView(s, semester, List.of(), List.of(), List.of());
    }

    @Transactional
    public AcademicDtos.TopicView createTopic(Long userId, AcademicDtos.TopicRequest request) {
        AcademicSubject subject = ownedSubject(userId, request.subjectId());
        if (request.parentTopicId() != null) {
            topicRepository.findByIdAndSubjectId(request.parentTopicId(), subject.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Parent topic not found"));
        }
        AcademicTopic t = new AcademicTopic();
        t.setSubjectId(subject.getId());
        t.setUnitName(clean(request.unitName(), 120));
        t.setTitle(clean(request.title(), 180));
        t.setParentTopicId(request.parentTopicId());
        t.setStatus(request.status() == null ? AcademicTopic.Status.NOT_STARTED : request.status());
        t.setEvidence(clean(request.evidence(), 1000));
        t.setDisplayOrder(request.displayOrder() == null ? 0 : request.displayOrder());
        return topicView(topicRepository.save(t));
    }

    @Transactional
    public AcademicDtos.AttendanceView recordAttendance(Long userId, AcademicDtos.AttendanceRequest request) {
        AcademicSubject subject = ownedSubject(userId, request.subjectId());
        validateAttendance(request.classesHeld(), request.classesAttended(), request.classesMissed());
        AcademicAttendance a = attendanceRepository.findBySubjectId(subject.getId()).orElseGet(AcademicAttendance::new);
        a.setSubjectId(subject.getId());
        a.setClassesHeld(request.classesHeld());
        a.setClassesAttended(request.classesAttended());
        a.setClassesMissed(request.classesMissed() == null ? Math.max(0, request.classesHeld() - request.classesAttended()) : request.classesMissed());
        a.setUpcomingClasses(request.upcomingClasses());
        a.setThresholdOverride(request.thresholdOverride());
        a = attendanceRepository.save(a);
        AcademicSemester semester = semesterRepository.findById(subject.getSemesterId()).orElseThrow();
        maybeNotifyAttendance(userId, subject, a, threshold(semester, a));
        return attendanceView(a, threshold(semester, a));
    }

    @Transactional
    public AcademicDtos.AssessmentView createAssessment(Long userId, AcademicDtos.AssessmentRequest request) {
        AcademicSubject subject = ownedSubject(userId, request.subjectId());
        if (request.topicId() != null) {
            topicRepository.findByIdAndSubjectId(request.topicId(), subject.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Topic not found"));
        }
        validateMarks(request.maxMarks(), request.obtainedMarks());
        AcademicAssessment a = new AcademicAssessment();
        a.setSubjectId(subject.getId());
        a.setName(clean(request.name(), 160));
        a.setType(request.type() == null ? AcademicAssessment.Type.OTHER : request.type());
        a.setMaxMarks(request.maxMarks());
        a.setObtainedMarks(request.obtainedMarks());
        a.setWeight(request.weight());
        a.setDate(request.date());
        a.setTopicId(request.topicId());
        return assessmentView(assessmentRepository.save(a));
    }

    @Transactional
    public AcademicDtos.AssignmentView createAssignment(Long userId, AcademicDtos.AssignmentRequest request) {
        AcademicSubject subject = ownedSubject(userId, request.subjectId());
        AcademicAssignment a = new AcademicAssignment();
        a.setSubjectId(subject.getId());
        a.setTitle(clean(request.title(), 180));
        a.setDescription(clean(request.description(), 2000));
        a.setDeadline(request.deadline());
        a.setPriority(request.priority() == null ? AcademicAssignment.Priority.MEDIUM : request.priority());
        a.setStatus(request.status() == null ? AcademicAssignment.Status.TODO : request.status());
        a.setSubmissionStatus(clean(request.submissionStatus(), 80));
        a.setEstimatedMinutes(request.estimatedMinutes());
        a = assignmentRepository.save(a);
        maybeNotifyAssignment(userId, subject, a);
        return assignmentView(a);
    }

    @Transactional
    public AcademicDtos.AssignmentView patchAssignment(Long userId, Long assignmentId, AcademicDtos.AssignmentPatchRequest request) {
        AcademicAssignment assignment = ownedAssignment(userId, assignmentId);
        if (request.status() != null) assignment.setStatus(request.status());
        if (request.priority() != null) assignment.setPriority(request.priority());
        if (request.deadline() != null) assignment.setDeadline(request.deadline());
        if (request.estimatedMinutes() != null) assignment.setEstimatedMinutes(request.estimatedMinutes());
        return assignmentView(assignmentRepository.save(assignment));
    }

    @Transactional
    public AcademicDtos.ExamView createExam(Long userId, AcademicDtos.ExamRequest request) {
        AcademicSubject subject = ownedSubject(userId, request.subjectId());
        AcademicExam e = new AcademicExam();
        e.setSubjectId(subject.getId());
        e.setName(clean(request.name(), 180));
        e.setType(request.type() == null ? AcademicExam.Type.OTHER : request.type());
        e.setDate(request.date());
        e.setStartTime(request.startTime());
        e.setEndTime(request.endTime());
        e.setLocation(clean(request.location(), 160));
        e.setSyllabus(clean(request.syllabus(), 4000));
        e.setStatus(request.status() == null ? AcademicExam.Status.SCHEDULED : request.status());
        e = examRepository.save(e);
        maybeNotifyExam(userId, subject, e);
        return examView(e);
    }

    @Transactional(readOnly = true)
    public AcademicDtos.DashboardView dashboard(Long userId) {
        Optional<AcademicSemester> active = semesterRepository.findFirstByUserIdAndStatusOrderByStartDateDescIdDesc(userId, AcademicSemester.Status.ACTIVE);
        if (active.isEmpty()) {
            return new AcademicDtos.DashboardView(null, List.of(), List.of(), List.of(), List.of(), List.of(),
                    new AcademicDtos.AnalyticsView(null, AcademicDtos.PerformanceState.INSUFFICIENT_DATA, null, null,
                            "GPA = sum(credit x grade point) / sum credits, only when grade points exist.", List.of(), List.of(),
                            AcademicDtos.WorkloadStatus.LOW, "No active semester records.", careerConnections(userId, List.of())),
                    List.of("Set up your current semester."));
        }
        return dashboardFor(userId, active.get());
    }

    @Transactional(readOnly = true)
    public AcademicDtos.SubjectDetailView subjectDetail(Long userId, Long subjectId) {
        AcademicSubject subject = ownedSubject(userId, subjectId);
        AcademicSemester semester = semesterRepository.findById(subject.getSemesterId()).orElseThrow();
        List<AcademicAssessment> assessments = assessmentRepository.findBySubjectIdOrderByDateAscIdAsc(subject.getId());
        List<AcademicAssignment> assignments = assignmentRepository.findBySubjectIdOrderByDeadlineAscIdAsc(subject.getId()).stream().map(this::effectiveAssignment).toList();
        List<AcademicExam> exams = examRepository.findBySubjectIdOrderByDateAscIdAsc(subject.getId());
        AcademicAttendance attendance = attendanceRepository.findBySubjectId(subject.getId()).orElse(null);
        List<AcademicTopic> topics = topicRepository.findBySubjectIdOrderByDisplayOrderAscIdAsc(subject.getId());
        AcademicDtos.SubjectView view = subjectView(subject, semester, assessments, assignments, exams);
        return new AcademicDtos.SubjectDetailView(view,
                attendance == null ? new AcademicDtos.AttendanceView(0, 0, 0, null, threshold(semester, null), AcademicDtos.AttendanceStatus.UNKNOWN, null) : attendanceView(attendance, threshold(semester, attendance)),
                assessments.stream().map(this::assessmentView).toList(),
                assignments.stream().map(this::assignmentView).toList(),
                exams.stream().map(this::examView).toList(),
                topics.stream().map(this::topicView).toList(),
                insights(view, topics, assessments, assignments, exams));
    }

    @Transactional(readOnly = true)
    public AcademicDtos.AiResponse ask(Long userId, AcademicDtos.AiAskRequest request) {
        AcademicDtos.DashboardView context = dashboard(userId);
        List<AcademicDtos.RecommendationView> recs = recommendations(context.semester(), subjectsFor(context));
        if (aiProvider != null && aiProvider.isEnabled()) {
            try {
                String answer = aiProvider.generate(academicSystemPrompt(), academicUserPrompt(context, request.question()));
                return new AcademicDtos.AiResponse(answer, true, recs);
            } catch (RuntimeException ignored) {
                // deterministic fallback below
            }
        }
        return new AcademicDtos.AiResponse(deterministicAnswer(context, request.question()), false, recs);
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.RecommendationView> studyPlan(Long userId, AcademicDtos.StudyPlanRequest request) {
        AcademicDtos.DashboardView d = dashboard(userId);
        return d.recommendations().isEmpty() ? recommendations(d.semester(), subjectsFor(d)) : d.recommendations();
    }

    @Transactional
    public AcademicDtos.RecommendationView acceptStudyPlan(Long userId, AcademicDtos.AcceptStudyPlanRequest request) {
        AcademicDtos.DashboardView d = dashboard(userId);
        AcademicDtos.RecommendationView rec = d.recommendations().stream()
                .filter(r -> r.id().equals(request.recommendationId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Academic recommendation not found"));
        LocalDate date = request.targetDate() == null ? LocalDate.now() : request.targetDate();
        int minutes = clamp(request.durationMinutes() == null ? rec.durationMinutes() : request.durationMinutes(), 10, 180);
        StudyPlan plan = studyPlanRepository.findByUserIdAndPlanDate(userId, date).orElseGet(() -> {
            StudyPlan p = new StudyPlan();
            p.setUserId(userId);
            p.setPlanDate(date);
            p.setWeekStart(date.with(DayOfWeek.MONDAY));
            p.setAvailableMinutes(120);
            p.setPlannedMinutes(0);
            p.setStrategy("Academic recommendation accepted by student.");
            return studyPlanRepository.save(p);
        });
        Long refId = rec.topicId() != null ? rec.topicId() : rec.subjectId();
        String refType = rec.topicId() != null ? "ACADEMIC_TOPIC" : "ACADEMIC_SUBJECT";
        if (!studyTaskRepository.existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(userId, date, refType, refId, StudyTask.Status.SKIPPED)) {
            StudyTask t = new StudyTask();
            t.setPlanId(plan.getId());
            t.setUserId(userId);
            t.setTargetDate(date);
            t.setTitle(clean(request.title(), 180) == null ? "Academic: " + rec.subject() : clean(request.title(), 180));
            t.setDescription(rec.reason());
            t.setEstimatedMinutes(minutes);
            t.setPriority(toStudyPriority(rec.priority()));
            t.setType(StudyTask.Type.LEARNING);
            t.setSource(StudyTask.Source.AI_MENTOR);
            t.setReason(rec.reason());
            t.setActionUrl(rec.actionUrl());
            t.setReferenceType(refType);
            t.setReferenceId(refId);
            studyTaskRepository.save(t);
            plan.setPlannedMinutes(plan.getPlannedMinutes() + minutes);
            studyPlanRepository.save(plan);
        }
        return rec;
    }

    @Transactional(readOnly = true)
    public AcademicDtos.ImportPreview previewImport(Long userId, AcademicDtos.ImportRequest request) {
        List<String> errors = validateImport(request);
        int rows = countImportRows(request);
        return new AcademicDtos.ImportPreview(Math.max(0, rows - errors.size()), errors.size(), errors, true);
    }

    @Transactional
    public AcademicDtos.ImportResult confirmImport(Long userId, AcademicDtos.ImportRequest request) {
        List<String> errors = validateImport(request);
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Import contains invalid academic rows: " + String.join("; ", errors));
        }
        int created = 0;
        if (request.semesters() != null) {
            for (AcademicDtos.SemesterRequest s : request.semesters()) {
                createSemester(userId, s);
                created++;
            }
        }
        if (request.subjects() != null) {
            for (AcademicDtos.SubjectRequest s : request.subjects()) {
                createSubject(userId, s);
                created++;
            }
        }
        if (request.topics() != null) {
            for (AcademicDtos.TopicRequest t : request.topics()) {
                createTopic(userId, t);
                created++;
            }
        }
        if (request.attendance() != null) {
            for (AcademicDtos.AttendanceRequest a : request.attendance()) {
                recordAttendance(userId, a);
                created++;
            }
        }
        if (request.assessments() != null) {
            for (AcademicDtos.AssessmentRequest a : request.assessments()) {
                createAssessment(userId, a);
                created++;
            }
        }
        if (request.assignments() != null) {
            for (AcademicDtos.AssignmentRequest a : request.assignments()) {
                createAssignment(userId, a);
                created++;
            }
        }
        if (request.exams() != null) {
            for (AcademicDtos.ExamRequest e : request.exams()) {
                createExam(userId, e);
                created++;
            }
        }
        return new AcademicDtos.ImportResult(created, List.of("Import confirmation created validated academic records. Existing records were not overwritten."));
    }

    @Transactional(readOnly = true)
    public List<AcademicDtos.AcademicCalendarItem> calendar(Long userId) {
        AcademicSemester semester = semesterRepository.findFirstByUserIdAndStatusOrderByStartDateDescIdDesc(userId, AcademicSemester.Status.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active semester not found"));
        List<AcademicSubject> subjects = subjectRepository.findBySemesterIdOrderByCodeAscIdAsc(semester.getId());
        List<Long> ids = subjects.stream().map(AcademicSubject::getId).toList();
        Map<Long, AcademicSubject> byId = subjects.stream().collect(java.util.stream.Collectors.toMap(AcademicSubject::getId, s -> s));
        LocalDate today = LocalDate.now();
        List<AcademicDtos.AcademicCalendarItem> items = new ArrayList<>();
        assignmentRepository.findBySubjectIdInAndDeadlineBetweenOrderByDeadlineAsc(ids, today.minusDays(7), today.plusDays(30))
                .forEach(a -> items.add(new AcademicDtos.AcademicCalendarItem("ASSIGNMENT", a.getTitle(), a.getDeadline(),
                        byId.get(a.getSubjectId()).getCode() + " - " + deadlineLabel(effectiveAssignment(a)), "/academic.html")));
        examRepository.findBySubjectIdInAndDateBetweenOrderByDateAsc(ids, today, today.plusDays(60))
                .forEach(e -> items.add(new AcademicDtos.AcademicCalendarItem("EXAM", e.getName(), e.getDate(),
                        byId.get(e.getSubjectId()).getCode() + " - " + countdown(e.getDate()), "/academic.html")));
        return items;
    }

    public AcademicDtos.ProjectionView attendanceProjection(int held, int attended, int upcoming, int miss) {
        if (held < 0 || attended < 0 || upcoming < 0 || miss < 0 || attended > held || miss > upcoming) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid attendance projection values.");
        }
        int attendAll = percent(attended + upcoming, held + upcoming);
        int missSome = percent(attended + Math.max(0, upcoming - miss), held + upcoming);
        return new AcademicDtos.ProjectionView(upcoming, attendAll, missSome,
                "(attended + future attended) / (held + upcoming) x 100",
                "If you attend the next " + upcoming + " classes, your projected attendance would be approximately " + attendAll + "%.");
    }

    private AcademicDtos.DashboardView dashboardFor(Long userId, AcademicSemester semester) {
        List<AcademicSubject> subjects = subjectRepository.findBySemesterIdOrderByCodeAscIdAsc(semester.getId());
        List<SubjectBundle> bundles = subjects.stream().map(s -> bundle(semester, s)).toList();
        List<AcademicDtos.SubjectView> subjectViews = bundles.stream().map(SubjectBundle::view).toList();
        List<AcademicAssignment> assignments = bundles.stream().flatMap(b -> b.assignments().stream()).sorted(Comparator.comparing(AcademicAssignment::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()))).limit(8).toList();
        List<AcademicExam> exams = bundles.stream().flatMap(b -> b.exams().stream()).filter(e -> e.getStatus() == AcademicExam.Status.SCHEDULED).sorted(Comparator.comparing(AcademicExam::getDate, Comparator.nullsLast(Comparator.naturalOrder()))).limit(8).toList();
        List<AcademicDtos.RiskView> risks = risks(semester, bundles);
        AcademicDtos.AnalyticsView analytics = analytics(userId, subjectViews, bundles, risks);
        List<AcademicDtos.RecommendationView> recommendations = recommendations(semesterView(semester), bundles);
        List<String> empty = new ArrayList<>();
        if (subjects.isEmpty()) empty.add("Add your subjects.");
        if (bundles.stream().allMatch(b -> b.assessments().isEmpty())) empty.add("Add assessments to track academic performance.");
        if (bundles.stream().allMatch(b -> b.attendance() == null)) empty.add("Start recording attendance.");
        if (exams.isEmpty()) empty.add("Add upcoming exams.");
        return new AcademicDtos.DashboardView(semesterView(semester), subjectViews, assignments.stream().map(this::assignmentView).toList(),
                exams.stream().map(this::examView).toList(), risks, recommendations, analytics, empty);
    }

    private SubjectBundle bundle(AcademicSemester semester, AcademicSubject subject) {
        List<AcademicAssessment> assessments = assessmentRepository.findBySubjectIdOrderByDateAscIdAsc(subject.getId());
        List<AcademicAssignment> assignments = assignmentRepository.findBySubjectIdOrderByDeadlineAscIdAsc(subject.getId()).stream().map(this::effectiveAssignment).toList();
        List<AcademicExam> exams = examRepository.findBySubjectIdOrderByDateAscIdAsc(subject.getId());
        AcademicAttendance attendance = attendanceRepository.findBySubjectId(subject.getId()).orElse(null);
        long topics = topicRepository.countBySubjectId(subject.getId());
        long mastered = topicRepository.countBySubjectIdAndStatus(subject.getId(), AcademicTopic.Status.MASTERED);
        return new SubjectBundle(subject, subjectView(subject, semester, assessments, assignments, exams), attendance, assessments, assignments, exams, topics, mastered);
    }

    private AcademicDtos.SubjectView subjectView(AcademicSubject s, AcademicSemester sem, List<AcademicAssessment> assessments, List<AcademicAssignment> assignments, List<AcademicExam> exams) {
        Integer attendance = attendanceRepository.findBySubjectId(s.getId()).map(a -> percent(a.getClassesAttended(), a.getClassesHeld())).orElse(null);
        AcademicDtos.AttendanceStatus attStatus = attendanceRepository.findBySubjectId(s.getId()).map(a -> attendanceStatus(attendance, threshold(sem, a))).orElse(AcademicDtos.AttendanceStatus.UNKNOWN);
        Integer performance = performance(assessments);
        int syllabus = syllabusPercent(s.getId());
        AcademicDtos.PerformanceState state = performanceState(performance);
        String risk = "Stable";
        if (attStatus == AcademicDtos.AttendanceStatus.CRITICAL) risk = "Low attendance";
        else if (state == AcademicDtos.PerformanceState.CRITICAL || state == AcademicDtos.PerformanceState.NEEDS_ATTENTION) risk = "Marks need attention";
        else if (assignments.stream().anyMatch(a -> effectiveAssignment(a).getStatus() == AcademicAssignment.Status.OVERDUE)) risk = "Overdue assignment";
        else if (exams.stream().anyMatch(e -> e.getDate() != null && !e.getDate().isBefore(LocalDate.now()) && ChronoUnit.DAYS.between(LocalDate.now(), e.getDate()) <= 3)) risk = "Exam approaching";
        return new AcademicDtos.SubjectView(s.getId(), s.getSemesterId(), s.getCode(), s.getName(), s.getCredits(), s.getFaculty(), s.getStatus(),
                s.getGrade(), s.getGradePoint(), attendance, performance, syllabus, state, attStatus, risk);
    }

    private AcademicDtos.SemesterView semesterView(AcademicSemester s) {
        return new AcademicDtos.SemesterView(s.getId(), s.getName(), s.getAcademicYear(), s.getStartDate(), s.getEndDate(), s.getStatus(), s.getAttendanceThreshold(), s.getGradeMethod());
    }

    private AcademicDtos.TopicView topicView(AcademicTopic t) {
        return new AcademicDtos.TopicView(t.getId(), t.getSubjectId(), t.getUnitName(), t.getTitle(), t.getParentTopicId(), t.getStatus(), t.getEvidence(), t.getDisplayOrder());
    }

    private AcademicDtos.AssessmentView assessmentView(AcademicAssessment a) {
        return new AcademicDtos.AssessmentView(a.getId(), a.getName(), a.getType(), a.getMaxMarks(), a.getObtainedMarks(), a.getWeight(), a.getDate(), percent(a.getObtainedMarks(), a.getMaxMarks()));
    }

    private AcademicDtos.AssignmentView assignmentView(AcademicAssignment a) {
        AcademicAssignment effective = effectiveAssignment(a);
        return new AcademicDtos.AssignmentView(effective.getId(), effective.getSubjectId(), effective.getTitle(), effective.getDeadline(), effective.getPriority(), effective.getStatus(), deadlineLabel(effective), effective.getEstimatedMinutes());
    }

    private AcademicDtos.ExamView examView(AcademicExam e) {
        return new AcademicDtos.ExamView(e.getId(), e.getSubjectId(), e.getName(), e.getType(), e.getDate(), e.getStartTime(), e.getEndTime(), e.getLocation(), countdown(e.getDate()));
    }

    private AcademicDtos.AttendanceView attendanceView(AcademicAttendance a, Integer threshold) {
        Integer percent = percent(a.getClassesAttended(), a.getClassesHeld());
        AcademicDtos.ProjectionView projection = a.getUpcomingClasses() == null ? null : attendanceProjection(a.getClassesHeld(), a.getClassesAttended(), a.getUpcomingClasses(), Math.min(2, a.getUpcomingClasses()));
        return new AcademicDtos.AttendanceView(a.getClassesAttended(), a.getClassesHeld(), a.getClassesMissed(), percent, threshold, attendanceStatus(percent, threshold), projection);
    }

    private List<AcademicDtos.RiskView> risks(AcademicSemester semester, List<SubjectBundle> bundles) {
        List<AcademicDtos.RiskView> risks = new ArrayList<>();
        for (SubjectBundle b : bundles) {
            Integer threshold = threshold(semester, b.attendance());
            Integer attendance = b.attendance() == null ? null : percent(b.attendance().getClassesAttended(), b.attendance().getClassesHeld());
            if (attendanceStatus(attendance, threshold) == AcademicDtos.AttendanceStatus.CRITICAL) {
                risks.add(new AcademicDtos.RiskView(AcademicDtos.RiskType.LOW_ATTENDANCE, "Low attendance", b.subject().getName() + ": " + attendance + "%", b.subject().getCode(), "HIGH"));
            }
            Integer perf = b.view().performancePercent();
            if (perf != null && perf < 50) risks.add(new AcademicDtos.RiskView(AcademicDtos.RiskType.LOW_MARKS, "Low marks", b.subject().getName() + ": " + perf + "%", b.subject().getCode(), "HIGH"));
            long overdue = b.assignments().stream().filter(a -> a.getStatus() == AcademicAssignment.Status.OVERDUE).count();
            if (overdue > 0) risks.add(new AcademicDtos.RiskView(AcademicDtos.RiskType.MISSED_ASSIGNMENTS, "Pending assignments", overdue + " overdue", b.subject().getCode(), "HIGH"));
            b.exams().stream().filter(e -> e.getDate() != null && !e.getDate().isBefore(LocalDate.now()) && ChronoUnit.DAYS.between(LocalDate.now(), e.getDate()) <= 3)
                    .findFirst().ifPresent(e -> risks.add(new AcademicDtos.RiskView(AcademicDtos.RiskType.EXAM_APPROACHING, "Exam approaching", b.subject().getName() + ": " + countdown(e.getDate()), b.subject().getCode(), "MEDIUM")));
            if (b.topicCount() >= 5 && syllabusPercent(b.subject().getId()) < 60) {
                risks.add(new AcademicDtos.RiskView(AcademicDtos.RiskType.SYLLABUS_BEHIND, "Syllabus behind", b.subject().getName() + ": " + syllabusPercent(b.subject().getId()) + "%", b.subject().getCode(), "MEDIUM"));
            }
        }
        return risks;
    }

    private AcademicDtos.AnalyticsView analytics(Long userId, List<AcademicDtos.SubjectView> subjects, List<SubjectBundle> bundles, List<AcademicDtos.RiskView> risks) {
        List<Integer> performances = subjects.stream().map(AcademicDtos.SubjectView::performancePercent).filter(Objects::nonNull).toList();
        Integer overall = performances.isEmpty() ? null : (int) Math.round(performances.stream().mapToInt(Integer::intValue).average().orElse(0));
        Integer gpa = gpa(bundles);
        List<String> weakSubjects = subjects.stream().filter(s -> s.performancePercent() != null && s.performancePercent() < 60).map(s -> s.name() + " (" + s.performancePercent() + "%)").toList();
        List<String> weakTopics = bundles.stream().flatMap(b -> topicRepository.findBySubjectIdOrderByDisplayOrderAscIdAsc(b.subject().getId()).stream()
                .filter(t -> t.getStatus() == AcademicTopic.Status.NOT_STARTED || t.getStatus() == AcademicTopic.Status.LEARNING)
                .limit(2).map(t -> b.subject().getName() + ": " + t.getTitle())).limit(6).toList();
        long upcomingAssignments = bundles.stream().flatMap(b -> b.assignments().stream()).filter(a -> a.getStatus() != AcademicAssignment.Status.COMPLETED && a.getDeadline() != null && !a.getDeadline().isAfter(LocalDate.now().plusDays(7))).count();
        long upcomingExams = bundles.stream().flatMap(b -> b.exams().stream()).filter(e -> e.getDate() != null && !e.getDate().isBefore(LocalDate.now()) && !e.getDate().isAfter(LocalDate.now().plusDays(7))).count();
        int workloadUnits = (int) upcomingAssignments + (int) upcomingExams * 2;
        AcademicDtos.WorkloadStatus workload = workloadUnits >= 8 ? AcademicDtos.WorkloadStatus.VERY_HIGH : workloadUnits >= 5 ? AcademicDtos.WorkloadStatus.HIGH : workloadUnits >= 2 ? AcademicDtos.WorkloadStatus.MODERATE : AcademicDtos.WorkloadStatus.LOW;
        return new AcademicDtos.AnalyticsView(overall, performanceState(overall), gpa, null,
                "GPA = sum(credit x grade point) / sum credits, only when grade points and credits exist.",
                weakSubjects, weakTopics, workload, "This week workload = assignments due in 7 days + exams in 7 days x 2.", careerConnections(userId, subjects));
    }

    private List<AcademicDtos.RecommendationView> recommendations(AcademicDtos.SemesterView semester, List<SubjectBundle> bundles) {
        if (semester == null) return List.of();
        List<AcademicDtos.RecommendationView> recs = new ArrayList<>();
        for (SubjectBundle b : bundles) {
            String reason = null;
            AcademicAssignment.Priority priority = AcademicAssignment.Priority.MEDIUM;
            if (b.view().attendanceStatus() == AcademicDtos.AttendanceStatus.CRITICAL) {
                reason = b.subject().getName() + " is prioritized because attendance is below the configured threshold.";
                priority = AcademicAssignment.Priority.CRITICAL;
            } else if (b.view().performancePercent() != null && b.view().performancePercent() < 60) {
                reason = b.subject().getName() + " is prioritized because recent assessment performance is below 60%.";
                priority = AcademicAssignment.Priority.HIGH;
            } else {
                Optional<AcademicExam> upcoming = b.exams().stream().filter(e -> e.getDate() != null && !e.getDate().isBefore(LocalDate.now())).min(Comparator.comparing(AcademicExam::getDate));
                if (upcoming.isPresent() && ChronoUnit.DAYS.between(LocalDate.now(), upcoming.get().getDate()) <= 7) {
                    reason = b.subject().getName() + " has " + upcoming.get().getName() + " in " + countdown(upcoming.get().getDate()) + ".";
                    priority = AcademicAssignment.Priority.HIGH;
                }
            }
            if (reason != null) {
                Optional<AcademicTopic> topic = topicRepository.findBySubjectIdOrderByDisplayOrderAscIdAsc(b.subject().getId()).stream()
                        .filter(t -> t.getStatus() == AcademicTopic.Status.NOT_STARTED || t.getStatus() == AcademicTopic.Status.LEARNING).findFirst();
                recs.add(new AcademicDtos.RecommendationView("academic-" + b.subject().getId(), b.subject().getId(), topic.map(AcademicTopic::getId).orElse(null),
                        b.subject().getName(), topic.map(AcademicTopic::getTitle).orElse(null), priority == AcademicAssignment.Priority.CRITICAL ? 60 : 45,
                        priority, reason, "/academic.html"));
            }
        }
        return recs.stream().limit(5).toList();
    }

    private List<String> insights(AcademicDtos.SubjectView view, List<AcademicTopic> topics, List<AcademicAssessment> assessments, List<AcademicAssignment> assignments, List<AcademicExam> exams) {
        List<String> list = new ArrayList<>();
        if (view.performancePercent() == null) list.add("Add assessments to calculate subject performance.");
        else list.add("Performance uses actual assessment marks; weighted formula is used only when weights exist for all assessments.");
        if (view.attendanceStatus() == AcademicDtos.AttendanceStatus.UNKNOWN) list.add("Attendance status is unknown until attendance data and a threshold are available.");
        if (topics.isEmpty()) list.add("Add syllabus topics to track completion.");
        if (assignments.stream().anyMatch(a -> a.getStatus() == AcademicAssignment.Status.OVERDUE)) list.add("Incomplete past-deadline assignments are shown as overdue; completed assignments are never marked overdue.");
        exams.stream().filter(e -> e.getDate() != null && !e.getDate().isBefore(LocalDate.now())).findFirst().ifPresent(e -> list.add(e.getName() + " is " + countdown(e.getDate()) + "."));
        return list;
    }

    private AcademicSemester ownedSemester(Long userId, Long semesterId) {
        if (semesterId == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Semester id is required.");
        return semesterRepository.findByIdAndUserId(semesterId, userId).orElseThrow(() -> new ResourceNotFoundException("Semester not found"));
    }

    private AcademicSubject ownedSubject(Long userId, Long subjectId) {
        if (subjectId == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Subject id is required.");
        AcademicSubject subject = subjectRepository.findById(subjectId).orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
        ownedSemester(userId, subject.getSemesterId());
        return subject;
    }

    private AcademicAssignment ownedAssignment(Long userId, Long assignmentId) {
        AcademicAssignment assignment = assignmentRepository.findById(assignmentId).orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));
        ownedSubject(userId, assignment.getSubjectId());
        return assignment;
    }

    private static void validateDates(LocalDate start, LocalDate end) {
        if (start != null && end != null && end.isBefore(start)) throw new ApiException(HttpStatus.BAD_REQUEST, "Semester end date cannot be before start date.");
    }

    private static void validateAttendance(int held, int attended, Integer missed) {
        if (attended > held) throw new ApiException(HttpStatus.BAD_REQUEST, "Classes attended cannot exceed classes held.");
        if (missed != null && missed > held) throw new ApiException(HttpStatus.BAD_REQUEST, "Classes missed cannot exceed classes held.");
    }

    private static void validateMarks(BigDecimal max, BigDecimal obtained) {
        if (max == null || max.compareTo(BigDecimal.ZERO) <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Max marks must be positive.");
        if (obtained == null || obtained.compareTo(BigDecimal.ZERO) < 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Marks cannot be negative.");
        if (obtained.compareTo(max) > 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Obtained marks cannot exceed max marks.");
    }

    private Integer threshold(AcademicSemester semester, AcademicAttendance attendance) {
        return attendance != null && attendance.getThresholdOverride() != null ? attendance.getThresholdOverride() : semester.getAttendanceThreshold();
    }

    private static Integer percent(Integer num, Integer den) {
        if (num == null || den == null || den == 0) return null;
        return (int) Math.round(num * 100.0 / den);
    }

    private static Integer percent(BigDecimal num, BigDecimal den) {
        if (num == null || den == null || den.compareTo(BigDecimal.ZERO) == 0) return null;
        return num.multiply(BigDecimal.valueOf(100)).divide(den, 0, RoundingMode.HALF_UP).intValue();
    }

    private Integer performance(List<AcademicAssessment> assessments) {
        if (assessments == null || assessments.isEmpty()) return null;
        boolean allWeighted = assessments.stream().allMatch(a -> a.getWeight() != null && a.getWeight().compareTo(BigDecimal.ZERO) > 0);
        if (allWeighted) {
            BigDecimal score = BigDecimal.ZERO;
            BigDecimal totalWeight = BigDecimal.ZERO;
            for (AcademicAssessment a : assessments) {
                Integer pct = percent(a.getObtainedMarks(), a.getMaxMarks());
                score = score.add(BigDecimal.valueOf(pct).multiply(a.getWeight()));
                totalWeight = totalWeight.add(a.getWeight());
            }
            return totalWeight.compareTo(BigDecimal.ZERO) == 0 ? null : score.divide(totalWeight, 0, RoundingMode.HALF_UP).intValue();
        }
        BigDecimal obtained = assessments.stream().map(AcademicAssessment::getObtainedMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal max = assessments.stream().map(AcademicAssessment::getMaxMarks).reduce(BigDecimal.ZERO, BigDecimal::add);
        return percent(obtained, max);
    }

    private int syllabusPercent(Long subjectId) {
        long total = topicRepository.countBySubjectId(subjectId);
        if (total == 0) return 0;
        return (int) Math.round(topicRepository.countBySubjectIdAndStatus(subjectId, AcademicTopic.Status.MASTERED) * 100.0 / total);
    }

    private static AcademicDtos.PerformanceState performanceState(Integer score) {
        if (score == null) return AcademicDtos.PerformanceState.INSUFFICIENT_DATA;
        if (score >= 80) return AcademicDtos.PerformanceState.STRONG;
        if (score >= 65) return AcademicDtos.PerformanceState.STABLE;
        if (score >= 50) return AcademicDtos.PerformanceState.NEEDS_ATTENTION;
        return AcademicDtos.PerformanceState.CRITICAL;
    }

    private static AcademicDtos.AttendanceStatus attendanceStatus(Integer percent, Integer threshold) {
        if (percent == null || threshold == null) return AcademicDtos.AttendanceStatus.UNKNOWN;
        if (percent >= threshold + 5) return AcademicDtos.AttendanceStatus.SAFE;
        if (percent >= threshold) return AcademicDtos.AttendanceStatus.WARNING;
        return AcademicDtos.AttendanceStatus.CRITICAL;
    }

    private AcademicAssignment effectiveAssignment(AcademicAssignment a) {
        if (a.getDeadline() != null && a.getDeadline().isBefore(LocalDate.now()) && a.getStatus() != AcademicAssignment.Status.COMPLETED) {
            a.setStatus(AcademicAssignment.Status.OVERDUE);
        }
        return a;
    }

    private static String deadlineLabel(AcademicAssignment a) {
        if (a.getStatus() == AcademicAssignment.Status.COMPLETED) return "Completed";
        if (a.getDeadline() == null) return "No deadline";
        long days = ChronoUnit.DAYS.between(LocalDate.now(), a.getDeadline());
        if (days < 0) return "Overdue";
        if (days == 0) return "Due Today";
        if (days == 1) return "Due Tomorrow";
        if (days <= 7) return "Due Soon";
        return "Upcoming";
    }

    private static String countdown(LocalDate date) {
        if (date == null) return "Date not set";
        long days = ChronoUnit.DAYS.between(LocalDate.now(), date);
        if (days < 0) return "Completed";
        if (days == 0) return "Today";
        if (days == 1) return "Tomorrow";
        return days + " days";
    }

    private Integer gpa(List<SubjectBundle> bundles) {
        BigDecimal weighted = BigDecimal.ZERO;
        int credits = 0;
        for (SubjectBundle b : bundles) {
            if (b.subject().getGradePoint() != null && b.subject().getCredits() != null && b.subject().getCredits() > 0) {
                weighted = weighted.add(b.subject().getGradePoint().multiply(BigDecimal.valueOf(b.subject().getCredits())));
                credits += b.subject().getCredits();
            }
        }
        if (credits == 0) return null;
        return weighted.divide(BigDecimal.valueOf(credits), 0, RoundingMode.HALF_UP).intValue();
    }

    private List<String> careerConnections(Long userId, List<AcademicDtos.SubjectView> subjects) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        String target = profile == null || profile.getCareerGoal() == null ? null : profile.getCareerGoal();
        if (target == null || subjects.isEmpty()) return List.of();
        return subjects.stream()
                .filter(s -> s.performancePercent() != null && s.performancePercent() < 70)
                .limit(3)
                .map(s -> s.name() + " may matter for " + target + " readiness if it maps to your target-role skills.")
                .toList();
    }

    private void maybeNotifyAttendance(Long userId, AcademicSubject subject, AcademicAttendance a, Integer threshold) {
        if (attendanceStatus(percent(a.getClassesAttended(), a.getClassesHeld()), threshold) == AcademicDtos.AttendanceStatus.CRITICAL) {
            notificationService.send(userId, NotificationType.LEARNING, "Attendance needs attention",
                    subject.getName() + " attendance is below the configured threshold.", NotificationPriority.HIGH,
                    "ACADEMIC_SUBJECT", subject.getId(), "/academic.html", null);
        }
    }

    private void maybeNotifyAssignment(Long userId, AcademicSubject subject, AcademicAssignment a) {
        if (a.getDeadline() != null && !a.getDeadline().isAfter(LocalDate.now().plusDays(3)) && a.getStatus() != AcademicAssignment.Status.COMPLETED) {
            notificationService.send(userId, NotificationType.LEARNING, "Assignment due",
                    subject.getCode() + ": " + a.getTitle() + " is " + deadlineLabel(effectiveAssignment(a)) + ".", NotificationPriority.NORMAL,
                    "ACADEMIC_ASSIGNMENT", a.getId(), "/academic.html", null);
        }
    }

    private void maybeNotifyExam(Long userId, AcademicSubject subject, AcademicExam e) {
        if (e.getDate() != null && !e.getDate().isBefore(LocalDate.now()) && ChronoUnit.DAYS.between(LocalDate.now(), e.getDate()) <= 7) {
            notificationService.send(userId, NotificationType.LEARNING, "Exam approaching",
                    subject.getCode() + ": " + e.getName() + " is " + countdown(e.getDate()) + ".", NotificationPriority.HIGH,
                    "ACADEMIC_EXAM", e.getId(), "/academic.html", null);
        }
    }

    private static StudyTask.Priority toStudyPriority(AcademicAssignment.Priority p) {
        return switch (p) {
            case CRITICAL -> StudyTask.Priority.CRITICAL;
            case HIGH -> StudyTask.Priority.HIGH;
            case LOW -> StudyTask.Priority.LOW;
            default -> StudyTask.Priority.MEDIUM;
        };
    }

    private static String academicSystemPrompt() {
        return "You are the StudentOS-AI Academic Copilot. Use only supplied academic records. Do not invent marks, attendance, GPA, exams, assignments, passwords, tokens, credentials, or certainty about outcomes. Be concise and explain why priorities were chosen.";
    }

    private static String academicUserPrompt(AcademicDtos.DashboardView d, String q) {
        return "Academic context: semester=" + (d.semester() == null ? "none" : d.semester().name())
                + ", subjects=" + d.subjects()
                + ", risks=" + d.risks()
                + ", analytics=" + d.analytics()
                + ". Question: " + q;
    }

    private static String deterministicAnswer(AcademicDtos.DashboardView d, String q) {
        if (d.semester() == null) return "Set up your current semester first. I cannot calculate attendance, marks, GPA or risks without academic records.";
        String strongest = d.subjects().stream().filter(s -> s.performancePercent() != null).max(Comparator.comparing(AcademicDtos.SubjectView::performancePercent)).map(AcademicDtos.SubjectView::name).orElse("not enough data");
        String weak = d.analytics().weakSubjects().isEmpty() ? "no weak subject from current marks" : String.join(", ", d.analytics().weakSubjects());
        String upcoming = d.exams().isEmpty() ? "no upcoming exams recorded" : d.exams().get(0).name() + " - " + d.exams().get(0).countdown();
        String pending = d.assignments().stream().filter(a -> a.status() != AcademicAssignment.Status.COMPLETED).count() + " pending assignments";
        String rec = d.recommendations().isEmpty() ? "Add more assessments, attendance and syllabus topics to unlock stronger recommendations." : d.recommendations().get(0).reason();
        return "Semester status: " + d.semester().name() + ". Strongest subject: " + strongest + ". Needs attention: " + weak
                + ". Upcoming: " + upcoming + ". Pending: " + pending + ". Recommended: " + rec
                + " AI recommendations are temporarily unavailable, so this answer uses deterministic academic records only.";
    }

    private static List<String> validateImport(AcademicDtos.ImportRequest request) {
        List<String> errors = new ArrayList<>();
        if (request == null) return List.of("Import body is required.");
        if (request.assessments() != null) {
            for (int i = 0; i < request.assessments().size(); i++) {
                AcademicDtos.AssessmentRequest a = request.assessments().get(i);
                if (a == null) errors.add("assessment[" + i + "]: row is required");
                else try { validateMarks(a.maxMarks(), a.obtainedMarks()); } catch (RuntimeException ex) { errors.add("assessment[" + i + "]: " + ex.getMessage()); }
            }
        }
        if (request.attendance() != null) {
            for (int i = 0; i < request.attendance().size(); i++) {
                AcademicDtos.AttendanceRequest a = request.attendance().get(i);
                if (a == null || a.classesHeld() == null || a.classesAttended() == null) errors.add("attendance[" + i + "]: held and attended are required");
                else try { validateAttendance(a.classesHeld(), a.classesAttended(), a.classesMissed()); } catch (RuntimeException ex) { errors.add("attendance[" + i + "]: " + ex.getMessage()); }
            }
        }
        return errors;
    }

    private static int countImportRows(AcademicDtos.ImportRequest r) {
        if (r == null) return 0;
        return size(r.semesters()) + size(r.subjects()) + size(r.topics()) + size(r.attendance()) + size(r.assessments()) + size(r.assignments()) + size(r.exams());
    }

    private static int size(List<?> v) { return v == null ? 0 : v.size(); }
    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        return v.length() <= max ? v : v.substring(0, max);
    }

    private List<SubjectBundle> subjectsFor(AcademicDtos.DashboardView d) {
        if (d.semester() == null) return List.of();
        AcademicSemester semester = semesterRepository.findById(d.semester().id()).orElse(null);
        return semester == null ? List.of() : subjectRepository.findBySemesterIdOrderByCodeAscIdAsc(semester.getId()).stream().map(s -> bundle(semester, s)).toList();
    }

    private record SubjectBundle(AcademicSubject subject, AcademicDtos.SubjectView view, AcademicAttendance attendance,
                                 List<AcademicAssessment> assessments, List<AcademicAssignment> assignments,
                                 List<AcademicExam> exams, long topicCount, long masteredTopics) {}
}

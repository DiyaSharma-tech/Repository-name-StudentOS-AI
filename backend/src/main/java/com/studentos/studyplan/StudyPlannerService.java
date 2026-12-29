package com.studentos.studyplan;

import com.studentos.achievement.AchievementService;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.*;
import com.studentos.coding.*;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.interview.repository.InterviewScoreRepository;
import com.studentos.notification.EventNotificationService;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementReadinessRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import com.studentos.roadmap.*;
import com.studentos.xp.XpService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.TextStyle;
import java.util.*;

@Service
public class StudyPlannerService {

    private static final int DEFAULT_DAILY_MINUTES = 120;
    private static final int MIN_DAILY_MINUTES = 30;
    private static final int MAX_DAILY_MINUTES = 300;

    private final StudyPlanRepository planRepository;
    private final StudyTaskRepository taskRepository;
    private final StudyPreferenceRepository preferenceRepository;
    private final WeeklyGoalRepository goalRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final CodingProblemRepository codingProblemRepository;
    private final UserCodingProgressRepository userCodingProgressRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository milestoneRepository;
    private final ResumeRepository resumeRepository;
    private final InterviewScoreRepository interviewScoreRepository;
    private final PlacementReadinessRepository readinessRepository;
    private final OpportunityRepository opportunityRepository;
    private final XpService xpService;
    private final AchievementService achievementService;
    private final EventNotificationService eventNotificationService;

    public StudyPlannerService(StudyPlanRepository planRepository,
                            StudyTaskRepository taskRepository,
                            StudyPreferenceRepository preferenceRepository,
                            WeeklyGoalRepository goalRepository,
                            UserRepository userRepository,
                            ProfileRepository profileRepository,
                            SubjectRepository subjectRepository,
                            TopicRepository topicRepository,
                            TopicProgressRepository topicProgressRepository,
                            CodingProblemRepository codingProblemRepository,
                            UserCodingProgressRepository userCodingProgressRepository,
                            CodingSubmissionRepository codingSubmissionRepository,
                            RoadmapRepository roadmapRepository,
                            RoadmapMilestoneRepository milestoneRepository,
                            ResumeRepository resumeRepository,
                            InterviewScoreRepository interviewScoreRepository,
                            PlacementReadinessRepository readinessRepository,
                            OpportunityRepository opportunityRepository,
                            XpService xpService,
                            AchievementService achievementService,
                            EventNotificationService eventNotificationService) {
        this.planRepository = planRepository;
        this.taskRepository = taskRepository;
        this.preferenceRepository = preferenceRepository;
        this.goalRepository = goalRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.codingProblemRepository = codingProblemRepository;
        this.userCodingProgressRepository = userCodingProgressRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.roadmapRepository = roadmapRepository;
        this.milestoneRepository = milestoneRepository;
        this.resumeRepository = resumeRepository;
        this.interviewScoreRepository = interviewScoreRepository;
        this.readinessRepository = readinessRepository;
        this.opportunityRepository = opportunityRepository;
        this.xpService = xpService;
        this.achievementService = achievementService;
        this.eventNotificationService = eventNotificationService;
    }

    @Transactional(readOnly = true)
    public StudyPlanDtos.PreferenceView getPreferences(Long userId) {
        return toPreferenceView(preferenceRepository.findByUserId(userId).orElseGet(this::defaultPreference));
    }

    @Transactional
    public StudyPlanDtos.PreferenceView updatePreferences(Long userId, StudyPlanDtos.PreferenceRequest request) {
        StudyPreference pref = preferenceRepository.findByUserId(userId).orElseGet(() -> {
            StudyPreference p = new StudyPreference();
            p.setUserId(userId);
            return p;
        });
        if (request.dailyMinutes() != null) {
            pref.setDailyMinutes(validateDailyMinutes(request.dailyMinutes()));
        }
        if (request.preferredFocus() != null) {
            pref.setPreferredFocus(request.preferredFocus());
        }
        if (request.preferredDifficulty() != null) {
            pref.setPreferredDifficulty(request.preferredDifficulty());
        }
        return toPreferenceView(preferenceRepository.save(pref));
    }

    @Transactional
    public StudyPlanDtos.PlanView today(Long userId) {
        return generateForDate(userId, LocalDate.now(), false, true);
    }

    @Transactional
    public StudyPlanDtos.PlanView generateToday(Long userId) {
        return generateForDate(userId, LocalDate.now(), true, true);
    }

    @Transactional
    public StudyPlanDtos.WeekView week(Long userId) {
        LocalDate start = weekStart(LocalDate.now());
        List<StudyPlanDtos.DayPlanView> days = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate date = start.plusDays(i);
            StudyPlanDtos.PlanView plan = generateForDate(userId, date, false, date.equals(LocalDate.now()));
            days.add(new StudyPlanDtos.DayPlanView(date, dayName(date), plan));
        }
        List<StudyPlanDtos.GoalView> goals = ensureWeeklyGoals(userId, start).stream()
                .map(this::toGoalView)
                .toList();
        return new StudyPlanDtos.WeekView(start, start.plusDays(6), days, goals);
    }

    @Transactional
    public StudyPlanDtos.TaskView startTask(Long userId, Long taskId) {
        StudyTask task = ownedTask(userId, taskId);
        if (task.getStatus() == StudyTask.Status.NOT_STARTED || task.getStatus() == StudyTask.Status.OVERDUE) {
            task.setStatus(StudyTask.Status.IN_PROGRESS);
            task.setStartedAt(LocalDateTime.now());
            task = taskRepository.save(task);
            eventNotificationService.studyTaskStarted(userId, task.getId(), task.getTitle());
        }
        return toTaskView(task);
    }

    @Transactional
    public StudyPlanDtos.TaskView completeTask(Long userId, Long taskId) {
        StudyTask task = ownedTask(userId, taskId);
        if (task.getStatus() == StudyTask.Status.COMPLETED) {
            return toTaskView(task);
        }
        if (task.getStatus() == StudyTask.Status.SKIPPED) {
            throw new ApiException(HttpStatus.CONFLICT, "Skipped tasks cannot be completed. Use the rescheduled task.");
        }
        LocalDateTime now = LocalDateTime.now();
        if (task.getStartedAt() == null) {
            task.setStartedAt(now);
        }
        task.setStatus(StudyTask.Status.COMPLETED);
        task.setCompletedAt(now);
        task = taskRepository.save(task);

        int xpEarned = xpService.awardStudyTaskCompletion(userId, task.getId(), task.getEstimatedMinutes());
        achievementService.evaluate(userId);
        eventNotificationService.studyTaskCompleted(userId, task.getId(), task.getTitle(), xpEarned);
        updatePlanStatus(task.getPlanId());
        updateWeeklyGoalProgress(userId, task);
        return toTaskView(task);
    }

    @Transactional
    public StudyPlanDtos.TaskView skipTask(Long userId, Long taskId, String reason) {
        StudyTask task = ownedTask(userId, taskId);
        if (task.getStatus() == StudyTask.Status.COMPLETED) {
            return toTaskView(task);
        }
        if (task.getStatus() != StudyTask.Status.SKIPPED) {
            task.setStatus(StudyTask.Status.SKIPPED);
            task.setSkippedAt(LocalDateTime.now());
            task.setSkipReason(clean(reason, 500));
            task = taskRepository.save(task);
            eventNotificationService.studyTaskSkipped(userId, task.getId(), task.getTitle());
            reschedule(task);
            updatePlanStatus(task.getPlanId());
        }
        return toTaskView(task);
    }

    @Transactional(readOnly = true)
    public StudyPlanDtos.ReviewView review(Long userId) {
        LocalDate start = weekStart(LocalDate.now());
        LocalDate end = start.plusDays(6);
        List<StudyTask> tasks = taskRepository.findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(userId, start, end);
        int planned = tasks.size();
        int completed = (int) tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.COMPLETED).count();
        int skipped = (int) tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.SKIPPED).count();
        int plannedMinutes = tasks.stream().mapToInt(StudyTask::getEstimatedMinutes).sum();
        int completedMinutes = tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.COMPLETED)
                .mapToInt(StudyTask::getEstimatedMinutes).sum();
        String improvement = completed == 0 ? "No completed planner tasks yet." : topCompletedType(tasks);
        String weakness = skipped > 0 ? topSkippedType(tasks) : nextWeakness(userId);
        String priority = nextWeakness(userId);
        return new StudyPlanDtos.ReviewView(start, end, planned, completed, skipped,
                planned == 0 ? 0 : (int) Math.round(completed * 100.0 / planned),
                plannedMinutes, completedMinutes, improvement, weakness, priority);
    }

    private StudyPlanDtos.PlanView generateForDate(Long userId, LocalDate date, boolean regenerate, boolean notify) {
        userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        StudyPreference pref = preferenceRepository.findByUserId(userId).orElseGet(this::defaultPreference);
        int available = validateDailyMinutes(pref.getDailyMinutes());
        StudyPlan plan = planRepository.findByUserIdAndPlanDate(userId, date).orElse(null);
        if (plan != null && !regenerate) {
            markOverdue(userId);
            return toPlanView(plan, taskRepository.findByPlanIdOrderByPriorityDescIdAsc(plan.getId()));
        }
        if (plan == null) {
            plan = new StudyPlan();
            plan.setUserId(userId);
            plan.setPlanDate(date);
            plan.setWeekStart(weekStart(date));
        } else {
            taskRepository.deleteByPlanIdAndStatus(plan.getId(), StudyTask.Status.NOT_STARTED);
        }
        plan.setAvailableMinutes(available);
        plan.setStatus(StudyPlan.Status.ACTIVE);
        plan.setStrategy(strategy(userId, pref));
        plan.setPlannedMinutes(0);
        plan = planRepository.save(plan);

        List<Candidate> candidates = candidates(userId, date, pref);
        List<StudyTask> tasks = materialize(userId, plan, date, candidates, available);
        plan.setPlannedMinutes(tasks.stream().mapToInt(StudyTask::getEstimatedMinutes).sum());
        plan = planRepository.save(plan);
        ensureWeeklyGoals(userId, plan.getWeekStart());
        if (notify && !tasks.isEmpty()) {
            eventNotificationService.studyPlanReady(userId, plan.getId(), tasks.size(), plan.getPlannedMinutes());
        }
        return toPlanView(plan, tasks);
    }

    private List<Candidate> candidates(Long userId, LocalDate date, StudyPreference pref) {
        List<Candidate> list = new ArrayList<>();
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        boolean profileIncomplete = profile == null || blank(profile.getCareerGoal())
                || blank(profile.getBranch()) || profile.getSemester() == null
                || profile.getSkills() == null || profile.getSkills().isEmpty();
        if (profileIncomplete) {
            list.add(candidate("Complete AI Identity", StudyTask.Type.PLACEMENT,
                    "Add branch, semester, skills and career goal to unlock stronger plans.",
                    20, StudyTask.Priority.HIGH, StudyTask.Source.PERSONALIZATION,
                    "Your profile is missing core personalization fields.", "/profile.html", "PROFILE", userId));
        }
        addInterviewCandidate(userId, list);
        addOpportunityCandidate(list);
        addResumeCandidate(userId, list);
        addPlacementCandidate(userId, list);
        addCodingCandidate(userId, list, pref);
        addRoadmapCandidate(userId, list);
        addClassroomCandidate(userId, list);
        list.sort(Comparator
                .comparingInt((Candidate c) -> priorityRank(c.priority()))
                .thenComparingInt(c -> focusRank(c.type(), pref.getPreferredFocus()))
                .thenComparing(Candidate::title));
        if (!date.equals(LocalDate.now())) {
            Collections.rotate(list, (int) (date.getDayOfWeek().getValue() % Math.max(1, list.size())));
        }
        return list;
    }

    private void addClassroomCandidate(Long userId, List<Candidate> list) {
        var lastAccessed = topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(userId);
        if (lastAccessed.isPresent()) {
            Topic resumeTopic = topicRepository.findByIdAndActiveTrue(lastAccessed.get().getTopicId()).orElse(null);
            if (resumeTopic != null) {
                Subject resumeSubject = subjectRepository.findByIdAndActiveTrue(resumeTopic.getSubjectId()).orElse(null);
                if (resumeSubject != null) {
                    list.add(candidate(resumeTopic.getTitle(), StudyTask.Type.LEARNING,
                            "Resume your " + resumeSubject.getName() + " classroom topic.",
                            clamp(resumeTopic.getEstimatedMinutes(), 20, 45), StudyTask.Priority.HIGH,
                            StudyTask.Source.CLASSROOM,
                            "Continue where you last left off in " + resumeSubject.getName() + ".",
                            "/topic.html?id=" + resumeTopic.getId(), "TOPIC", resumeTopic.getId()));
                    return;
                }
            }
        }

        Set<Long> completed = new HashSet<>(topicProgressRepository.findCompletedActiveTopicIdsByUserId(userId));
        for (Subject subject : subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()) {
            for (Topic topic : topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(subject.getId())) {
                if (!completed.contains(topic.getId())) {
                    list.add(candidate(topic.getTitle(), StudyTask.Type.LEARNING,
                            "Complete the next " + subject.getName() + " classroom topic.",
                            clamp(topic.getEstimatedMinutes(), 20, 45), StudyTask.Priority.MEDIUM,
                            StudyTask.Source.CLASSROOM,
                            "This is the next incomplete topic in " + subject.getName() + ".",
                            "/topic.html?id=" + topic.getId(), "TOPIC", topic.getId()));
                    return;
                }
            }
        }
    }

    private void addCodingCandidate(Long userId, List<Candidate> list, StudyPreference pref) {
        Set<Long> solved = userCodingProgressRepository.findByUserId(userId).stream()
                .filter(UserCodingProgress::isSolved)
                .map(UserCodingProgress::getProblemId)
                .collect(java.util.stream.Collectors.toSet());
        CodingProblem.Difficulty difficulty = pref.getPreferredDifficulty() == StudyPreference.Difficulty.INTENSIVE
                ? CodingProblem.Difficulty.MEDIUM : CodingProblem.Difficulty.EASY;
        codingProblemRepository.findAllActive().stream()
                .filter(p -> !solved.contains(p.getId()))
                .filter(p -> p.getDifficulty() == difficulty || difficulty == CodingProblem.Difficulty.EASY)
                .findFirst()
                .ifPresent(problem -> {
                    long solvedCount = codingSubmissionRepository.countSolvedByUserId(userId);
                    StudyTask.Priority priority = solvedCount < 5 ? StudyTask.Priority.HIGH : StudyTask.Priority.MEDIUM;
                    list.add(candidate(problem.getTitle(), StudyTask.Type.CODING,
                            "Practice one real coding problem from the arena.",
                            45, priority, StudyTask.Source.CODING,
                            solvedCount < 5 ? "Coding practice has fewer than 5 solved problems." : "Keeps DSA consistency active.",
                            "/coding.html", "CODING_PROBLEM", problem.getId()));
                });
    }

    private void addRoadmapCandidate(Long userId, List<Candidate> list) {
        roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .flatMap(r -> milestoneRepository.findFirstByRoadmapIdAndStatusInOrderBySequenceAsc(
                        r.getId(), List.of(RoadmapMilestone.Status.IN_PROGRESS, RoadmapMilestone.Status.AVAILABLE)))
                .ifPresent(m -> list.add(candidate(m.getTitle(), StudyTask.Type.ROADMAP,
                        "Move the next roadmap milestone forward.",
                        40, StudyTask.Priority.MEDIUM, StudyTask.Source.ROADMAP,
                        "This is the next available milestone in your active roadmap.",
                        "/roadmap.html", "ROADMAP_MILESTONE", m.getId())));
    }

    private void addResumeCandidate(Long userId, List<Candidate> list) {
        Optional<Resume> resume = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId);
        if (resume.isEmpty()) {
            list.add(candidate("Create or upload resume", StudyTask.Type.RESUME,
                    "Create a resume so StudentOS can analyze readiness.",
                    25, StudyTask.Priority.HIGH, StudyTask.Source.RESUME,
                    "No resume exists yet.", "/resume.html", "RESUME", userId));
            return;
        }
        Integer ats = resume.get().getAtsScore();
        if (ats == null || ats < 70) {
            list.add(candidate("Improve resume ATS", StudyTask.Type.RESUME,
                    "Review project, skills and keyword sections before applying.",
                    25, StudyTask.Priority.HIGH, StudyTask.Source.RESUME,
                    ats == null ? "Resume has not been analyzed yet." : "Resume ATS score is below 70.",
                    "/resume-analysis.html", "RESUME", resume.get().getId()));
        }
    }

    private void addInterviewCandidate(Long userId, List<Candidate> list) {
        Integer latest = interviewScoreRepository.findFirstByUserIdOrderByCompletedAtDesc(userId)
                .map(s -> s.getOverallScore()).orElse(null);
        if (latest == null || latest < 65) {
            list.add(candidate("Mock interview practice", StudyTask.Type.INTERVIEW,
                    "Complete a short mock interview or review feedback.",
                    20, latest == null ? StudyTask.Priority.MEDIUM : StudyTask.Priority.HIGH,
                    StudyTask.Source.INTERVIEW,
                    latest == null ? "No mock interview score exists yet." : "Latest interview score is below 65.",
                    "/interview.html", "MOCK_INTERVIEW", userId));
        }
    }

    private void addPlacementCandidate(Long userId, List<Candidate> list) {
        readinessRepository.findByUserId(userId).ifPresent(r -> {
            if (r.getOverall() < 65) {
                String weakest = weakestPlacementArea(r.getDsa(), r.getResumeScore(), r.getInterview(), r.getCoreCs());
                list.add(candidate("Improve placement readiness", StudyTask.Type.PLACEMENT,
                        "Spend time on the weakest placement readiness dimension: " + weakest + ".",
                        20, StudyTask.Priority.HIGH, StudyTask.Source.PLACEMENT,
                        "Placement readiness is below 65%.", "/placement.html", "PLACEMENT_READINESS", r.getId()));
            }
        });
    }

    private void addOpportunityCandidate(List<Candidate> list) {
        LocalDateTime now = LocalDateTime.now();
        opportunityRepository.findByStatus(Opportunity.Status.ACTIVE).stream()
                .filter(o -> o.getApplicationDeadline() != null)
                .filter(o -> !o.getApplicationDeadline().isBefore(now))
                .min(Comparator.comparing(Opportunity::getApplicationDeadline))
                .ifPresent(o -> {
                    long days = Duration.between(now, o.getApplicationDeadline()).toDays();
                    if (days <= 3) {
                        list.add(candidate("Review " + o.getTitle(), StudyTask.Type.OPPORTUNITY,
                                "Review this real opportunity before its deadline.",
                                20, StudyTask.Priority.HIGH, StudyTask.Source.OPPORTUNITY,
                                "Application deadline is within " + Math.max(0, days) + " day(s).",
                                "/opportunity-details.html?id=" + o.getId(), "OPPORTUNITY", o.getId()));
                    }
                });
    }

    private List<StudyTask> materialize(Long userId, StudyPlan plan, LocalDate date, List<Candidate> candidates, int available) {
        List<StudyTask> tasks = new ArrayList<>(taskRepository.findByPlanIdOrderByPriorityDescIdAsc(plan.getId()));
        int used = tasks.stream().filter(t -> t.getStatus() != StudyTask.Status.SKIPPED).mapToInt(StudyTask::getEstimatedMinutes).sum();
        for (Candidate c : candidates) {
            if (used + c.minutes() > available) {
                continue;
            }
            if (c.referenceId() != null && taskRepository.existsByUserIdAndTargetDateAndReferenceTypeAndReferenceIdAndStatusNot(
                    userId, date, c.referenceType(), c.referenceId(), StudyTask.Status.SKIPPED)) {
                continue;
            }
            StudyTask t = new StudyTask();
            t.setPlanId(plan.getId());
            t.setUserId(userId);
            t.setTargetDate(date);
            t.setTitle(c.title());
            t.setType(c.type());
            t.setDescription(c.description());
            t.setEstimatedMinutes(c.minutes());
            t.setPriority(c.priority());
            t.setSource(c.source());
            t.setReason(c.reason());
            t.setActionUrl(c.actionUrl());
            t.setReferenceType(c.referenceType());
            t.setReferenceId(c.referenceId());
            tasks.add(taskRepository.save(t));
            used += c.minutes();
            if (tasks.size() >= 4) {
                break;
            }
        }
        return tasks;
    }

    private void reschedule(StudyTask skipped) {
        LocalDate target = skipped.getTargetDate().plusDays(1);
        StudyPlan plan = findOrCreateReschedulePlan(skipped.getUserId(), target);
        int planned = taskRepository.findByPlanIdOrderByPriorityDescIdAsc(plan.getId()).stream()
                .filter(t -> t.getStatus() != StudyTask.Status.SKIPPED)
                .mapToInt(StudyTask::getEstimatedMinutes).sum();
        if (planned + skipped.getEstimatedMinutes() > plan.getAvailableMinutes()) {
            target = target.plusDays(1);
            plan = findOrCreateReschedulePlan(skipped.getUserId(), target);
        }
        StudyTask copy = new StudyTask();
        copy.setPlanId(plan.getId());
        copy.setUserId(skipped.getUserId());
        copy.setTargetDate(target);
        copy.setTitle(skipped.getTitle());
        copy.setType(skipped.getType());
        copy.setDescription(skipped.getDescription());
        copy.setEstimatedMinutes(skipped.getEstimatedMinutes());
        copy.setPriority(skipped.getPriority());
        copy.setSource(skipped.getSource());
        copy.setReason(skipped.getReason());
        copy.setActionUrl(skipped.getActionUrl());
        copy.setReferenceType(skipped.getReferenceType());
        copy.setReferenceId(skipped.getReferenceId());
        copy.setRescheduledFrom(skipped.getTargetDate());
        copy = taskRepository.save(copy);
        recalcPlanMinutes(plan.getId());
        eventNotificationService.studyTaskRescheduled(skipped.getUserId(), copy.getId(), copy.getTitle());
    }

    private StudyPlan findOrCreateReschedulePlan(Long userId, LocalDate target) {
        return planRepository.findByUserIdAndPlanDate(userId, target).orElseGet(() -> {
            StudyPlan p = new StudyPlan();
            p.setUserId(userId);
            p.setPlanDate(target);
            p.setWeekStart(weekStart(target));
            p.setAvailableMinutes(preferenceRepository.findByUserId(userId)
                    .map(StudyPreference::getDailyMinutes).orElse(DEFAULT_DAILY_MINUTES));
            p.setStrategy("Rescheduled from a skipped task.");
            return planRepository.save(p);
        });
    }

    private List<WeeklyGoal> ensureWeeklyGoals(Long userId, LocalDate start) {
        List<WeeklyGoal> existing = goalRepository.findByUserIdAndStartDateOrderByIdAsc(userId, start);
        if (!existing.isEmpty()) {
            return existing;
        }
        LocalDate end = start.plusDays(6);
        List<WeeklyGoal> goals = new ArrayList<>();
        goals.add(goal(userId, "Complete 4 study tasks", "Finish focused planner work this week.", WeeklyGoal.Type.CAREER, 4, start, end));
        if (codingSubmissionRepository.countSolvedByUserId(userId) < 10) {
            goals.add(goal(userId, "Solve 3 coding problems", "Build DSA consistency from current coding baseline.", WeeklyGoal.Type.CODING, 3, start, end));
        }
        resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .filter(r -> r.getAtsScore() == null || r.getAtsScore() < 75)
                .ifPresentOrElse(r -> goals.add(goal(userId, "Improve resume score", "Complete one resume improvement session.", WeeklyGoal.Type.RESUME, 1, start, end)),
                        () -> roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                                .ifPresent(r -> goals.add(goal(userId, "Complete one roadmap milestone", "Move your active roadmap forward.", WeeklyGoal.Type.ROADMAP, 1, start, end))));
        return goalRepository.saveAll(goals.size() > 3 ? goals.subList(0, 3) : goals);
    }

    private WeeklyGoal goal(Long userId, String title, String description, WeeklyGoal.Type type, int target, LocalDate start, LocalDate end) {
        WeeklyGoal g = new WeeklyGoal();
        g.setUserId(userId);
        g.setTitle(title);
        g.setDescription(description);
        g.setType(type);
        g.setTarget(target);
        g.setCurrent(0);
        g.setStartDate(start);
        g.setEndDate(end);
        return g;
    }

    private void updateWeeklyGoalProgress(Long userId, StudyTask task) {
        List<WeeklyGoal> goals = goalRepository.findByUserIdAndStartDateOrderByIdAsc(userId, weekStart(task.getTargetDate()));
        for (WeeklyGoal goal : goals) {
            if (goal.getType() == WeeklyGoal.Type.CAREER
                    || goal.getType().name().equals(task.getType().name())) {
                goal.setCurrent(Math.min(goal.getTarget(), goal.getCurrent() + 1));
                goal.setStatus(goal.getCurrent() >= goal.getTarget() ? WeeklyGoal.Status.COMPLETED : WeeklyGoal.Status.IN_PROGRESS);
                goalRepository.save(goal);
            }
        }
    }

    private void updatePlanStatus(Long planId) {
        planRepository.findById(planId).ifPresent(plan -> {
            List<StudyTask> tasks = taskRepository.findByPlanIdOrderByPriorityDescIdAsc(planId);
            boolean allDone = !tasks.isEmpty() && tasks.stream().allMatch(t -> t.getStatus() == StudyTask.Status.COMPLETED || t.getStatus() == StudyTask.Status.SKIPPED);
            plan.setStatus(allDone ? StudyPlan.Status.COMPLETED : StudyPlan.Status.ACTIVE);
            planRepository.save(plan);
        });
    }

    private void markOverdue(Long userId) {
        LocalDate today = LocalDate.now();
        taskRepository.findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(userId, today.minusDays(30), today.minusDays(1))
                .stream()
                .filter(t -> t.getStatus() == StudyTask.Status.NOT_STARTED || t.getStatus() == StudyTask.Status.IN_PROGRESS)
                .forEach(t -> {
                    t.setStatus(StudyTask.Status.OVERDUE);
                    taskRepository.save(t);
                });
    }

    private void recalcPlanMinutes(Long planId) {
        planRepository.findById(planId).ifPresent(plan -> {
            int planned = taskRepository.findByPlanIdOrderByPriorityDescIdAsc(planId).stream()
                    .filter(t -> t.getStatus() != StudyTask.Status.SKIPPED)
                    .mapToInt(StudyTask::getEstimatedMinutes).sum();
            plan.setPlannedMinutes(planned);
            planRepository.save(plan);
        });
    }

    private StudyTask ownedTask(Long userId, Long taskId) {
        if (taskId == null || taskId <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid task id.");
        }
        return taskRepository.findByIdAndUserId(taskId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Study task not found"));
    }

    private StudyPlanDtos.PlanView toPlanView(StudyPlan plan, List<StudyTask> tasks) {
        int completedTasks = (int) tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.COMPLETED).count();
        int completedMinutes = tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.COMPLETED)
                .mapToInt(StudyTask::getEstimatedMinutes).sum();
        return new StudyPlanDtos.PlanView(plan.getId(), plan.getPlanDate(), plan.getAvailableMinutes(),
                tasks.stream().filter(t -> t.getStatus() != StudyTask.Status.SKIPPED).mapToInt(StudyTask::getEstimatedMinutes).sum(),
                completedTasks, tasks.size(), completedMinutes,
                Math.max(0, plan.getAvailableMinutes() - completedMinutes), plan.getStrategy(),
                tasks.stream().map(this::toTaskView).toList());
    }

    private StudyPlanDtos.TaskView toTaskView(StudyTask t) {
        return new StudyPlanDtos.TaskView(t.getId(), t.getTitle(), t.getType(), t.getDescription(),
                t.getEstimatedMinutes(), t.getPriority(), t.getSource(), t.getReason(), t.getActionUrl(),
                t.getStatus() == StudyTask.Status.COMPLETED, t.getStatus(), t.getTargetDate(),
                t.getStartedAt(), t.getCompletedAt(), t.getCreatedAt());
    }

    private StudyPlanDtos.GoalView toGoalView(WeeklyGoal g) {
        return new StudyPlanDtos.GoalView(g.getId(), g.getTitle(), g.getDescription(), g.getType(),
                g.getTarget(), g.getCurrent(), g.getStatus(), g.getStartDate(), g.getEndDate());
    }

    private StudyPlanDtos.PreferenceView toPreferenceView(StudyPreference p) {
        return new StudyPlanDtos.PreferenceView(p.getDailyMinutes(), p.getPreferredFocus(), p.getPreferredDifficulty());
    }

    private StudyPreference defaultPreference() {
        StudyPreference p = new StudyPreference();
        p.setDailyMinutes(DEFAULT_DAILY_MINUTES);
        p.setPreferredFocus(StudyPreference.Focus.BALANCED);
        p.setPreferredDifficulty(StudyPreference.Difficulty.MODERATE);
        return p;
    }

    private String strategy(Long userId, StudyPreference pref) {
        String weakness = nextWeakness(userId);
        return "Focus: " + pref.getPreferredFocus() + ". Difficulty: " + pref.getPreferredDifficulty()
                + ". Priority: " + weakness + ".";
    }

    private String nextWeakness(Long userId) {
        return readinessRepository.findByUserId(userId)
                .map(r -> weakestPlacementArea(r.getDsa(), r.getResumeScore(), r.getInterview(), r.getCoreCs()))
                .orElseGet(() -> codingSubmissionRepository.countSolvedByUserId(userId) < 5 ? "Coding practice" : "Roadmap consistency");
    }

    private static String weakestPlacementArea(int dsa, int resume, int interview, int coreCs) {
        int min = Math.min(Math.min(dsa, resume), Math.min(interview, coreCs));
        if (min == dsa) return "Coding";
        if (min == resume) return "Resume";
        if (min == interview) return "Interview";
        return "Core CS";
    }

    private static Candidate candidate(String title, StudyTask.Type type, String description, int minutes,
                                       StudyTask.Priority priority, StudyTask.Source source, String reason,
                                       String actionUrl, String referenceType, Long referenceId) {
        return new Candidate(title, type, description, clamp(minutes, 10, 90), priority, source, reason, actionUrl, referenceType, referenceId);
    }

    private static int priorityRank(StudyTask.Priority priority) {
        return switch (priority) {
            case CRITICAL -> 0;
            case HIGH -> 1;
            case MEDIUM -> 2;
            case LOW -> 3;
        };
    }

    private static int focusRank(StudyTask.Type type, StudyPreference.Focus focus) {
        if (focus == StudyPreference.Focus.BALANCED) return 1;
        return switch (focus) {
            case LEARNING -> type == StudyTask.Type.LEARNING || type == StudyTask.Type.ROADMAP ? 0 : 1;
            case CODING -> type == StudyTask.Type.CODING ? 0 : 1;
            case CAREER -> type == StudyTask.Type.RESUME || type == StudyTask.Type.INTERVIEW ? 0 : 1;
            case PLACEMENT -> type == StudyTask.Type.PLACEMENT || type == StudyTask.Type.OPPORTUNITY ? 0 : 1;
            default -> 1;
        };
    }

    private static int validateDailyMinutes(int minutes) {
        if (minutes < MIN_DAILY_MINUTES || minutes > MAX_DAILY_MINUTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Daily study time must be between 30 and 300 minutes.");
        }
        return minutes;
    }

    private static LocalDate weekStart(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    private static String dayName(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) return null;
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String topCompletedType(List<StudyTask> tasks) {
        return tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.COMPLETED)
                .collect(java.util.stream.Collectors.groupingBy(t -> t.getType().name(), java.util.stream.Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " consistency").orElse("Study consistency");
    }

    private static String topSkippedType(List<StudyTask> tasks) {
        return tasks.stream().filter(t -> t.getStatus() == StudyTask.Status.SKIPPED)
                .collect(java.util.stream.Collectors.groupingBy(t -> t.getType().name(), java.util.stream.Collectors.counting()))
                .entrySet().stream().max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " tasks were skipped").orElse("Skipped tasks");
    }

    private record Candidate(String title, StudyTask.Type type, String description, int minutes,
                             StudyTask.Priority priority, StudyTask.Source source, String reason,
                             String actionUrl, String referenceType, Long referenceId) {}
}

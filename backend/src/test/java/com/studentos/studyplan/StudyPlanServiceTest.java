package com.studentos.studyplan;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.Subject;
import com.studentos.classroom.SubjectRepository;
import com.studentos.classroom.Topic;
import com.studentos.classroom.TopicRepository;
import com.studentos.coding.CodingProblem;
import com.studentos.coding.CodingProblemRepository;
import com.studentos.common.ApiException;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.xp.XpTransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudyPlanServiceTest {

    @Autowired private StudyPlannerService studyPlanService;
    @Autowired private StudyPreferenceRepository preferenceRepository;
    @Autowired private StudyTaskRepository taskRepository;
    @Autowired private StudyPlanRepository planRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ProfileRepository profileRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private TopicRepository topicRepository;
    @Autowired private CodingProblemRepository codingProblemRepository;
    @Autowired private XpTransactionRepository xpTransactionRepository;

    @Test
    void limitedTimePlanNeverExceedsAvailableMinutes() {
        Long userId = seedStudent("limited@studentos.com");
        seedClassroom();
        seedCodingProblem();
        setPreference(userId, 60);

        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);

        assertTrue(plan.plannedMinutes() <= 60);
        assertFalse(plan.tasks().isEmpty());
    }

    @Test
    void newStudentGetsOnboardingFocusedPlan() {
        Long userId = seedUser("new@studentos.com");
        seedClassroom();

        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);

        assertTrue(plan.tasks().stream().anyMatch(t -> t.title().contains("AI Identity")));
        assertTrue(plan.tasks().stream().anyMatch(t -> t.type() == StudyTask.Type.LEARNING));
    }

    @Test
    void skipReschedulesWithoutXpPenalty() {
        Long userId = seedStudent("skip@studentos.com");
        seedClassroom();
        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);
        Long taskId = plan.tasks().get(0).id();

        StudyPlanDtos.TaskView skipped = studyPlanService.skipTask(userId, taskId, "Not today");

        assertEquals(StudyTask.Status.SKIPPED, skipped.status());
        assertEquals(0, xpTransactionRepository.sumAmountByUserId(userId));
        assertTrue(taskRepository.findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(
                        userId, plan.date().plusDays(1), plan.date().plusDays(2))
                .stream().anyMatch(t -> t.getRescheduledFrom() != null));
    }

    @Test
    void rescheduleSearchesUntilItFindsADayWithEnoughCapacity() {
        Long userId = seedStudent("reschedule-capacity@studentos.com");
        setPreference(userId, 120);
        LocalDate today = java.time.LocalDate.now();

        StudyPlan originalPlan = new StudyPlan();
        originalPlan.setUserId(userId);
        originalPlan.setPlanDate(today);
        originalPlan.setWeekStart(today.with(java.time.DayOfWeek.MONDAY));
        originalPlan.setAvailableMinutes(120);
        originalPlan.setPlannedMinutes(30);
        originalPlan.setStrategy("Test plan");
        originalPlan = planRepository.save(originalPlan);

        StudyTask skipped = new StudyTask();
        skipped.setPlanId(originalPlan.getId());
        skipped.setUserId(userId);
        skipped.setTargetDate(today);
        skipped.setTitle("Skipped study task");
        skipped.setType(StudyTask.Type.LEARNING);
        skipped.setDescription("Test rescheduling");
        skipped.setEstimatedMinutes(30);
        skipped.setPriority(StudyTask.Priority.MEDIUM);
        skipped.setSource(StudyTask.Source.CLASSROOM);
        skipped.setStatus(StudyTask.Status.NOT_STARTED);
        skipped.setReferenceType("TOPIC");
        skipped.setReferenceId(9001L);
        skipped = taskRepository.save(skipped);

        for (int offset = 1; offset <= 2; offset++) {
            LocalDate busyDate = today.plusDays(offset);
            StudyPlan busyPlan = new StudyPlan();
            busyPlan.setUserId(userId);
            busyPlan.setPlanDate(busyDate);
            busyPlan.setWeekStart(busyDate.with(java.time.DayOfWeek.MONDAY));
            busyPlan.setAvailableMinutes(120);
            busyPlan.setPlannedMinutes(120);
            busyPlan.setStrategy("Busy day");
            busyPlan = planRepository.save(busyPlan);

            StudyTask busyTask = new StudyTask();
            busyTask.setPlanId(busyPlan.getId());
            busyTask.setUserId(userId);
            busyTask.setTargetDate(busyDate);
            busyTask.setTitle("Existing full-day task");
            busyTask.setType(StudyTask.Type.CODING);
            busyTask.setDescription("Occupies all available time");
            busyTask.setEstimatedMinutes(120);
            busyTask.setPriority(StudyTask.Priority.HIGH);
            busyTask.setSource(StudyTask.Source.CODING);
            busyTask.setStatus(StudyTask.Status.NOT_STARTED);
            taskRepository.save(busyTask);
        }

        studyPlanService.skipTask(userId, skipped.getId(), "No time today");

        StudyTask moved = taskRepository.findByUserIdAndTargetDateBetweenOrderByTargetDateAscPriorityDescIdAsc(
                        userId, today.plusDays(1), today.plusDays(3)).stream()
                .filter(task -> today.equals(task.getRescheduledFrom()))
                .findFirst().orElseThrow();
        assertEquals(today.plusDays(3), moved.getTargetDate());
    }

    @Test
    void rescheduleHandlesTaskLongerThanUpdatedDailyPreference() {
        Long userId = seedStudent("reschedule-long-task@studentos.com");
        setPreference(userId, 30);
        LocalDate today = LocalDate.now();

        StudyPlan originalPlan = new StudyPlan();
        originalPlan.setUserId(userId);
        originalPlan.setPlanDate(today);
        originalPlan.setWeekStart(today.with(java.time.DayOfWeek.MONDAY));
        originalPlan.setAvailableMinutes(30);
        originalPlan.setPlannedMinutes(45);
        originalPlan.setStrategy("Test plan");
        originalPlan = planRepository.save(originalPlan);

        StudyTask task = new StudyTask();
        task.setPlanId(originalPlan.getId());
        task.setUserId(userId);
        task.setTargetDate(today);
        task.setTitle("Previously planned longer task");
        task.setType(StudyTask.Type.LEARNING);
        task.setDescription("Preference changed after task creation");
        task.setEstimatedMinutes(45);
        task.setPriority(StudyTask.Priority.MEDIUM);
        task.setSource(StudyTask.Source.CLASSROOM);
        task.setStatus(StudyTask.Status.NOT_STARTED);
        task.setReferenceType("TOPIC");
        task.setReferenceId(9002L);
        task = taskRepository.save(task);

        studyPlanService.skipTask(userId, task.getId(), "Reschedule");

        StudyPlan nextPlan = planRepository.findByUserIdAndPlanDate(userId, today.plusDays(1)).orElseThrow();
        assertEquals(45, nextPlan.getAvailableMinutes());
    }

    @Test
    void doubleCompleteAwardsXpOnce() {
        Long userId = seedStudent("complete@studentos.com");
        seedClassroom();
        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);
        Long taskId = plan.tasks().get(0).id();

        studyPlanService.completeTask(userId, taskId);
        studyPlanService.completeTask(userId, taskId);

        assertEquals(1, xpTransactionRepository.findAll().stream()
                .filter(tx -> tx.getUserId().equals(userId)
                        && tx.getSource().equals("STUDY_TASK_COMPLETED")
                        && tx.getReferenceId().equals(taskId))
                .count());
    }

    @Test
    void crossUserTaskAccessIsRejected() {
        Long userA = seedStudent("owner@studentos.com");
        Long userB = seedStudent("intruder@studentos.com");
        seedClassroom();
        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userA);

        assertThrows(RuntimeException.class, () -> studyPlanService.completeTask(userB, plan.tasks().get(0).id()));
    }

    @Test
    void invalidPreferenceMinutesRejected() {
        Long userId = seedStudent("invalid-pref@studentos.com");
        assertThrows(ApiException.class, () -> studyPlanService.updatePreferences(
                userId,
                new StudyPlanDtos.PreferenceRequest(10, StudyPreference.Focus.BALANCED, StudyPreference.Difficulty.MODERATE)));
    }

    private Long seedStudent(String email) {
        Long userId = seedUser(email);
        User user = userRepository.findById(userId).orElseThrow();
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setCareerGoal("Backend Developer");
        profile.setBranch("CSE");
        profile.setSemester(5);
        profile.setSkills(List.of("Java"));
        profileRepository.save(profile);
        return userId;
    }

    private Long seedUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setName("Planner Student");
        user.setPasswordHash("hash");
        user.setPhone("9" + Math.abs(email.hashCode()));
        user.setRole(User.Role.STUDENT);
        user = userRepository.save(user);
        return user.getId();
    }

    private void setPreference(Long userId, int minutes) {
        StudyPreference pref = new StudyPreference();
        pref.setUserId(userId);
        pref.setDailyMinutes(minutes);
        pref.setPreferredFocus(StudyPreference.Focus.BALANCED);
        pref.setPreferredDifficulty(StudyPreference.Difficulty.MODERATE);
        preferenceRepository.save(pref);
    }

    private void seedClassroom() {
        Subject subject = new Subject();
        subject.setName("Java");
        subject.setCode("JAVA-" + System.nanoTime());
        subject.setDescription("Java fundamentals");
        subject.setDisplayOrder(1);
        subject = subjectRepository.save(subject);

        Topic topic = new Topic();
        topic.setSubjectId(subject.getId());
        topic.setTitle("Java OOP");
        topic.setDescription("Object-oriented programming");
        topic.setContent("Classes, objects, encapsulation");
        topic.setEstimatedMinutes(30);
        topic.setDisplayOrder(1);
        topicRepository.save(topic);
    }

    private void seedCodingProblem() {
        CodingProblem problem = new CodingProblem();
        problem.setSlug("binary-search-" + System.nanoTime());
        problem.setTitle("Binary Search Basics");
        problem.setDescription("Find a target in a sorted array.");
        problem.setDifficulty(CodingProblem.Difficulty.EASY);
        problem.setTopic(CodingProblem.Topic.SEARCHING);
        problem.setSampleInput("5 3");
        problem.setSampleOutput("2");
        problem.setStarterCodeJava("class Solution {}");
        problem.setStarterCodePython("print('todo')");
        problem.setStarterCodeJs("console.log('todo')");
        codingProblemRepository.save(problem);
    }
}

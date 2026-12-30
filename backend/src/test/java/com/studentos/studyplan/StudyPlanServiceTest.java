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
    void marksPastTasksOverdueEvenWhenTodayHasNoPlanYet() {
        Long userId = seedStudent("overdue-no-plan@studentos.com");
        LocalDate yesterday = LocalDate.now().minusDays(1);

        StudyPlan previousPlan = new StudyPlan();
        previousPlan.setUserId(userId);
        previousPlan.setPlanDate(yesterday);
        previousPlan.setWeekStart(yesterday.minusDays(yesterday.getDayOfWeek().getValue() - 1L));
        previousPlan.setAvailableMinutes(120);
        previousPlan.setPlannedMinutes(30);
        previousPlan = planRepository.save(previousPlan);

        StudyTask pastTask = new StudyTask();
        pastTask.setPlanId(previousPlan.getId());
        pastTask.setUserId(userId);
        pastTask.setType(StudyTask.Type.LEARNING);
        pastTask.setTitle("Yesterday's topic");
        pastTask.setDescription("Finish the pending topic.");
        pastTask.setEstimatedMinutes(30);
        pastTask.setPriority(StudyTask.Priority.MEDIUM);
        pastTask.setSource(StudyTask.Source.CLASSROOM);
        pastTask.setTargetDate(yesterday);
        taskRepository.save(pastTask);

        assertTrue(planRepository.findByUserIdAndPlanDate(userId, LocalDate.now()).isEmpty());

        studyPlanService.generateToday(userId);

        assertEquals(StudyTask.Status.OVERDUE,
                taskRepository.findByIdAndUserId(pastTask.getId(), userId).orElseThrow().getStatus());
    }

    @Test
    void marksTasksOlderThanThirtyDaysOverdue() {
        Long userId = seedStudent("old-overdue@studentos.com");
        LocalDate oldDate = LocalDate.now().minusDays(31);

        StudyPlan oldPlan = new StudyPlan();
        oldPlan.setUserId(userId);
        oldPlan.setPlanDate(oldDate);
        oldPlan.setWeekStart(oldDate.minusDays(oldDate.getDayOfWeek().getValue() - 1L));
        oldPlan.setAvailableMinutes(120);
        oldPlan.setPlannedMinutes(30);
        oldPlan = planRepository.save(oldPlan);

        StudyTask oldTask = new StudyTask();
        oldTask.setPlanId(oldPlan.getId());
        oldTask.setUserId(userId);
        oldTask.setType(StudyTask.Type.LEARNING);
        oldTask.setTitle("Old unfinished topic");
        oldTask.setDescription("Finish the old topic.");
        oldTask.setEstimatedMinutes(30);
        oldTask.setPriority(StudyTask.Priority.MEDIUM);
        oldTask.setSource(StudyTask.Source.CLASSROOM);
        oldTask.setTargetDate(oldDate);
        taskRepository.save(oldTask);

        studyPlanService.generateToday(userId);

        assertEquals(StudyTask.Status.OVERDUE,
                taskRepository.findByIdAndUserId(oldTask.getId(), userId).orElseThrow().getStatus());
    }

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

package com.studentos.studyplan;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.Subject;
import com.studentos.classroom.SubjectRepository;
import com.studentos.classroom.Topic;
import com.studentos.classroom.TopicRepository;
import com.studentos.coding.CodingProblem;
import com.studentos.coding.UserCodingProgress;
import com.studentos.coding.UserCodingProgressRepository;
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
    @Autowired private UserCodingProgressRepository userCodingProgressRepository;
    @Autowired private XpTransactionRepository xpTransactionRepository;

    @Test
    void plannerSkipsSolvedCodingProblemsWithoutLoadingAllProgress() {
        Long userId = seedStudent("coding-plan@studentos.com");
        CodingProblem solved = createCodingProblem("Solved problem");
        CodingProblem next = createCodingProblem("Next problem");
        UserCodingProgress progress = new UserCodingProgress();
        progress.setUserId(userId);
        progress.setProblemId(solved.getId());
        progress.setSolved(true);
        userCodingProgressRepository.save(progress);

        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);

        assertTrue(plan.tasks().stream().anyMatch(task -> task.title().equals("Next problem")));
        assertFalse(plan.tasks().stream().anyMatch(task -> task.title().equals("Solved problem")));
    }

    private CodingProblem createCodingProblem(String title) {
        CodingProblem problem = new CodingProblem();
        problem.setSlug(title.toLowerCase().replace(" ", "-") + "-" + System.nanoTime());
        problem.setTitle(title);
        problem.setDescription("Practice problem");
        problem.setDifficulty(CodingProblem.Difficulty.EASY);
        problem.setTopic(CodingProblem.Topic.ARRAYS);
        problem.setSampleInput("1");
        problem.setSampleOutput("1");
        problem.setStarterCodeJava("class Solution {}");
        problem.setStarterCodePython("print(1)");
        problem.setStarterCodeJs("console.log(1)");
        return codingProblemRepository.save(problem);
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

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
    @Autowired private com.studentos.roadmap.RoadmapRepository roadmapRepository;
    @Autowired private com.studentos.roadmap.RoadmapMilestoneRepository roadmapMilestoneRepository;

    @Test
    void plannerSelectsNextMilestoneFromLatestActiveRoadmapInOneLookup() {
        Long userId = seedStudent("roadmap-plan@studentos.com");
        com.studentos.roadmap.Roadmap roadmap = new com.studentos.roadmap.Roadmap();
        roadmap.setUserId(userId);
        roadmap.setName("Backend roadmap");
        roadmap.setStatus(com.studentos.roadmap.Roadmap.Status.ACTIVE);
        roadmap.setVersion(3);
        roadmap = roadmapRepository.save(roadmap);

        com.studentos.roadmap.Roadmap newerRoadmap = new com.studentos.roadmap.Roadmap();
        newerRoadmap.setUserId(userId);
        newerRoadmap.setName("Updated backend roadmap");
        newerRoadmap.setStatus(com.studentos.roadmap.Roadmap.Status.ACTIVE);
        newerRoadmap.setVersion(3);
        newerRoadmap = roadmapRepository.save(newerRoadmap);

        com.studentos.roadmap.RoadmapMilestone newerMilestone = new com.studentos.roadmap.RoadmapMilestone();
        newerMilestone.setRoadmapId(newerRoadmap.getId());
        newerMilestone.setUserId(userId);
        newerMilestone.setTitle("Design API contract");
        newerMilestone.setSequence(1);
        newerMilestone.setStatus(com.studentos.roadmap.RoadmapMilestone.Status.AVAILABLE);
        roadmapMilestoneRepository.save(newerMilestone);

        com.studentos.roadmap.RoadmapMilestone milestone = new com.studentos.roadmap.RoadmapMilestone();
        milestone.setRoadmapId(roadmap.getId());
        milestone.setUserId(userId);
        milestone.setTitle("Build REST API");
        milestone.setSequence(1);
        milestone.setStatus(com.studentos.roadmap.RoadmapMilestone.Status.AVAILABLE);
        roadmapMilestoneRepository.save(milestone);

        com.studentos.roadmap.RoadmapMilestone laterMilestone = new com.studentos.roadmap.RoadmapMilestone();
        laterMilestone.setRoadmapId(roadmap.getId());
        laterMilestone.setUserId(userId);
        laterMilestone.setTitle("Deploy REST API");
        laterMilestone.setSequence(2);
        laterMilestone.setStatus(com.studentos.roadmap.RoadmapMilestone.Status.AVAILABLE);
        roadmapMilestoneRepository.save(laterMilestone);

        StudyPlanDtos.PlanView plan = studyPlanService.generateToday(userId);

        assertTrue(plan.tasks().stream().anyMatch(task -> task.title().equals("Design API contract")));
        assertTrue(plan.tasks().stream().noneMatch(task -> task.title().equals("Build REST API")));
        assertTrue(plan.tasks().stream().noneMatch(task -> task.title().equals("Deploy REST API")));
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

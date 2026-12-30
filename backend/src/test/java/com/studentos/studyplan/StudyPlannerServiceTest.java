package com.studentos.studyplan;

import com.studentos.achievement.AchievementService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.*;
import com.studentos.coding.*;
import com.studentos.interview.repository.InterviewScoreRepository;
import com.studentos.notification.EventNotificationService;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementReadinessRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.roadmap.*;
import com.studentos.xp.XpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyPlannerServiceTest {

    @Mock private StudyPlanRepository planRepository;
    @Mock private StudyTaskRepository taskRepository;
    @Mock private StudyPreferenceRepository preferenceRepository;
    @Mock private WeeklyGoalRepository goalRepository;
    @Mock private UserRepository userRepository;
    @Mock private ProfileRepository profileRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private TopicRepository topicRepository;
    @Mock private TopicProgressRepository topicProgressRepository;
    @Mock private CodingProblemRepository codingProblemRepository;
    @Mock private UserCodingProgressRepository userCodingProgressRepository;
    @Mock private CodingSubmissionRepository codingSubmissionRepository;
    @Mock private RoadmapRepository roadmapRepository;
    @Mock private RoadmapMilestoneRepository milestoneRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private InterviewScoreRepository interviewScoreRepository;
    @Mock private PlacementReadinessRepository readinessRepository;
    @Mock private OpportunityRepository opportunityRepository;
    @Mock private XpService xpService;
    @Mock private AchievementService achievementService;
    @Mock private EventNotificationService eventNotificationService;

    private StudyPlannerService service;

    @BeforeEach
    void setUp() {
        service = new StudyPlannerService(planRepository, taskRepository, preferenceRepository,
                goalRepository, userRepository, profileRepository, subjectRepository,
                topicRepository, topicProgressRepository, codingProblemRepository,
                userCodingProgressRepository, codingSubmissionRepository, roadmapRepository,
                milestoneRepository, resumeRepository, interviewScoreRepository,
                readinessRepository, opportunityRepository, xpService, achievementService,
                eventNotificationService);
    }

    @Test
    void preferenceCreationLocksUserBeforeCheckingExistingPreference() {
        when(userRepository.findByIdForStudyPlanUpdate(12L)).thenReturn(Optional.of(new User()));
        when(preferenceRepository.findByUserId(12L)).thenReturn(Optional.empty());
        when(preferenceRepository.save(any(StudyPreference.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        StudyPlanDtos.PreferenceView result = service.updatePreferences(
                12L, new StudyPlanDtos.PreferenceRequest(150, null, null));

        assertEquals(150, result.dailyMinutes());
        InOrder order = inOrder(userRepository, preferenceRepository);
        order.verify(userRepository).findByIdForStudyPlanUpdate(12L);
        order.verify(preferenceRepository).findByUserId(12L);
    }
}

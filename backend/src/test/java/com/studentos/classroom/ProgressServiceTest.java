package com.studentos.classroom;

import com.studentos.achievement.AchievementService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.notification.EventNotificationService;
import com.studentos.xp.XpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock private TopicRepository topicRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private TopicProgressRepository topicProgressRepository;
    @Mock private XpService xpService;
    @Mock private AchievementService achievementService;
    @Mock private UserRepository userRepository;
    @Mock private EventNotificationService eventNotificationService;

    private ProgressService progressService;

    @BeforeEach
    void setUp() {
        progressService = new ProgressService(topicRepository, subjectRepository,
                topicProgressRepository, xpService, achievementService,
                userRepository, eventNotificationService);
    }

    @Test
    void overallProgressExcludesTopicsUnderInactiveSubjects() {
        Subject activeSubject = new Subject();
        activeSubject.setId(31L);
        activeSubject.setName("Active");
        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(activeSubject));
        when(topicRepository.countBySubjectIdAndActiveTrue(31L)).thenReturn(2L);
        when(topicProgressRepository.countCompletedByUserInActiveSubjects(9L)).thenReturn(1L);
        when(topicProgressRepository.countCompletedByUserInSubject(9L, 31L)).thenReturn(1L);

        ClassroomProgressDTO result = progressService.getOverallProgress(9L);

        org.junit.jupiter.api.Assertions.assertEquals(50, result.overallPercentage());
        org.junit.jupiter.api.Assertions.assertEquals(1L, result.completedTopics());
        org.junit.jupiter.api.Assertions.assertEquals(2L, result.totalTopics());
        verify(topicProgressRepository).countCompletedByUserInActiveSubjects(9L);
        verify(topicProgressRepository, never()).countCompletedByUserInActiveTopics(9L);
    }

    @Test
    void completingTopicInInactiveSubjectIsRejectedBeforeProgressOrXpChanges() {
        User user = new User();
        user.setId(9L);
        Topic topic = new Topic();
        topic.setId(20L);
        topic.setSubjectId(30L);
        topic.setActive(true);

        when(userRepository.findById(9L)).thenReturn(Optional.of(user));
        when(topicRepository.findByIdAndActiveTrue(20L)).thenReturn(Optional.of(topic));
        when(subjectRepository.findByIdAndActiveTrue(30L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> progressService.completeTopic(9L, 20L));

        verify(topicProgressRepository, never()).findByUserIdAndTopicId(anyLong(), anyLong());
        verify(topicProgressRepository, never()).save(any(TopicProgress.class));
        verifyNoInteractions(xpService, achievementService, eventNotificationService);
    }
}

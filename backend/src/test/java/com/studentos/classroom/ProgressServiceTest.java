package com.studentos.classroom;

import com.studentos.achievement.AchievementService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.notification.EventNotificationService;
import com.studentos.xp.XpService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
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

    private ProgressService service() {
        return new ProgressService(topicRepository, subjectRepository, topicProgressRepository,
                xpService, achievementService, userRepository, eventNotificationService);
    }

    @Test
    void completingTopicStoresFullProgressAndAwardsXpOnce() {
        Topic topic = topic(11L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(new User()));
        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic));
        when(topicProgressRepository.findByUserIdAndTopicId(7L, 11L)).thenReturn(Optional.empty());
        when(xpService.awardTopicCompletion(7L, 11L, Topic.Difficulty.EASY)).thenReturn(10);
        when(subjectRepository.findById(3L)).thenReturn(Optional.of(subject(3L, "Data Structures")));

        var result = service().completeTopic(7L, 11L);

        ArgumentCaptor<TopicProgress> captor = ArgumentCaptor.forClass(TopicProgress.class);
        verify(topicProgressRepository).save(captor.capture());
        TopicProgress saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(7L);
        assertThat(saved.getTopicId()).isEqualTo(11L);
        assertThat(saved.isCompleted()).isTrue();
        assertThat(saved.getProgressPercentage()).isEqualTo(100);
        assertThat(saved.getStartedAt()).isNotNull();
        assertThat(saved.getCompletedAt()).isNotNull();
        assertThat(saved.getLastAccessedAt()).isNotNull();
        assertThat(result.completed()).isTrue();
        assertThat(result.alreadyCompleted()).isFalse();
        assertThat(result.xpEarned()).isEqualTo(10);
        verify(eventNotificationService).classroomTopicCompleted(7L, 11L, "Binary Search in Data Structures", 10);
        verify(achievementService).evaluate(7L);
    }

    @Test
    void completingAlreadyCompletedTopicDoesNotAwardXpOrDuplicateEvents() {
        TopicProgress existing = new TopicProgress();
        existing.setUserId(7L);
        existing.setTopicId(11L);
        existing.setCompleted(true);
        existing.setProgressPercentage(100);
        when(userRepository.findById(7L)).thenReturn(Optional.of(new User()));
        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic(11L)));
        when(topicProgressRepository.findByUserIdAndTopicId(7L, 11L)).thenReturn(Optional.of(existing));

        var result = service().completeTopic(7L, 11L);

        assertThat(result.completed()).isTrue();
        assertThat(result.alreadyCompleted()).isTrue();
        assertThat(result.xpEarned()).isZero();
        verify(topicProgressRepository, never()).save(any());
        verifyNoInteractions(xpService, achievementService, eventNotificationService);
    }

    @Test
    void completionRejectsUnknownUserBeforeReadingTopic() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().completeTopic(404L, 11L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
        verifyNoInteractions(topicRepository, topicProgressRepository, xpService,
                achievementService, eventNotificationService);
    }

    @Test
    void completionRejectsInactiveOrUnknownTopic() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(new User()));
        when(topicRepository.findByIdAndActiveTrue(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().completeTopic(7L, 404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Topic not found");
        verifyNoInteractions(topicProgressRepository, xpService,
                achievementService, eventNotificationService);
    }


    @Test
    void progressMapUsesOneUserScopedBulkLookup() {
        TopicProgress first = new TopicProgress();
        first.setUserId(7L);
        first.setTopicId(11L);
        TopicProgress second = new TopicProgress();
        second.setUserId(7L);
        second.setTopicId(12L);
        when(topicProgressRepository.findByUserIdAndTopicIdIn(7L, java.util.List.of(11L, 12L)))
                .thenReturn(java.util.List.of(first, second));

        var result = service().getProgressMapForTopics(7L, java.util.List.of(11L, 12L));

        assertThat(result).containsOnlyKeys(11L, 12L);
        assertThat(result.get(11L)).isSameAs(first);
        assertThat(result.get(12L)).isSameAs(second);
        verify(topicProgressRepository).findByUserIdAndTopicIdIn(7L, java.util.List.of(11L, 12L));
        verify(topicProgressRepository, never()).findByUserIdAndTopicId(anyLong(), anyLong());
    }

    @Test
    void emptyProgressMapDoesNotQueryRepository() {
        assertThat(service().getProgressMapForTopics(7L, java.util.List.of())).isEmpty();
        verifyNoInteractions(topicProgressRepository);
    }


    @Test
    void overallProgressUsesBulkTopicAndCompletionCounts() {
        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc())
                .thenReturn(java.util.List.of(subject(3L, "Data Structures"), subject(4L, "Databases")));
        when(topicRepository.findActiveTopicCountsBySubjectIds(java.util.List.of(3L, 4L)))
                .thenReturn(java.util.List.<Object[]>of(new Object[]{3L, 5L}, new Object[]{4L, 2L}));
        when(topicProgressRepository.findCompletedTopicCountsBySubjectId(7L))
                .thenReturn(java.util.List.<Object[]>of(new Object[]{3L, 2L}, new Object[]{4L, 1L}));

        var result = service().getOverallProgress(7L);

        assertThat(result.totalTopics()).isEqualTo(7L);
        assertThat(result.completedTopics()).isEqualTo(3L);
        assertThat(result.overallProgress()).isEqualTo(43);
        assertThat(result.subjects()).hasSize(2);
        verify(topicRepository).findActiveTopicCountsBySubjectIds(java.util.List.of(3L, 4L));
        verify(topicProgressRepository).findCompletedTopicCountsBySubjectId(7L);
        verify(topicRepository, never()).countBySubjectIdAndActiveTrue(anyLong());
        verify(topicProgressRepository, never()).countCompletedByUserInSubject(anyLong(), anyLong());
    }

    @Test
    void overallProgressWithNoActiveSubjectsDoesNotQueryCounts() {
        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()).thenReturn(java.util.List.of());

        var result = service().getOverallProgress(7L);

        assertThat(result.totalTopics()).isZero();
        assertThat(result.completedTopics()).isZero();
        assertThat(result.overallProgress()).isZero();
        assertThat(result.subjects()).isEmpty();
        verifyNoInteractions(topicRepository, topicProgressRepository);
    }

    private Topic topic(Long id) {
        Topic topic = new Topic();
        topic.setId(id);
        topic.setSubjectId(3L);
        topic.setTitle("Binary Search");
        topic.setDescription("Topic description");
        topic.setContent("Topic content");
        topic.setDifficulty(Topic.Difficulty.EASY);
        return topic;
    }

    private Subject subject(Long id, String name) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setName(name);
        subject.setCode("DS");
        subject.setDescription("Subject description");
        return subject;
    }
}

package com.studentos.classroom;

import com.studentos.classroom.dto.TopicDetailDTO;
import com.studentos.profile.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassroomLearningContinuityTest {

    @Mock private SubjectRepository subjectRepository;
    @Mock private TopicRepository topicRepository;
    @Mock private TopicProgressRepository topicProgressRepository;
    @Mock private LearningResourceRepository learningResourceRepository;
    @Mock private ProfileRepository profileRepository;

    @Test
    void openingTopicCreatesStartedProgressAndUpdatesLastAccessedAt() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        Topic topic = topic(11L, 3L, "Binary Search");
        Subject subject = subject(3L, "Data Structures");

        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic));
        when(subjectRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(subject));
        when(topicProgressRepository.findByUserIdAndTopicId(7L, 11L)).thenReturn(Optional.empty());
        when(learningResourceRepository.findByTopicIdOrderByDisplayOrderAsc(11L)).thenReturn(List.of());

        TopicDetailDTO result = service.getTopic(7L, 11L);

        ArgumentCaptor<TopicProgress> captor = ArgumentCaptor.forClass(TopicProgress.class);
        verify(topicProgressRepository).save(captor.capture());
        TopicProgress saved = captor.getValue();

        assertThat(result.id()).isEqualTo(11L);
        assertThat(saved.getUserId()).isEqualTo(7L);
        assertThat(saved.getTopicId()).isEqualTo(11L);
        assertThat(saved.getStartedAt()).isNotNull();
        assertThat(saved.getLastAccessedAt()).isNotNull();
        assertThat(saved.getProgressPercentage()).isZero();
        assertThat(saved.isCompleted()).isFalse();
    }

    @Test
    void recommendationResumesMostRecentlyAccessedIncompleteTopicBeforeOtherSuggestions() {
        ClassroomRecommendationService service = new ClassroomRecommendationService(
                subjectRepository, topicRepository, topicProgressRepository, profileRepository);
        TopicProgress progress = new TopicProgress();
        progress.setUserId(7L);
        progress.setTopicId(11L);
        progress.setStartedAt(LocalDateTime.now().minusHours(1));
        progress.setLastAccessedAt(LocalDateTime.now());

        Topic topic = topic(11L, 3L, "Binary Search");
        Subject subject = subject(3L, "Data Structures");

        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(subject));
        when(topicProgressRepository.findCompletedActiveTopicIdsByUserId(7L)).thenReturn(List.of());
        when(topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(7L))
                .thenReturn(Optional.of(progress));
        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic));
        when(subjectRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(subject));

        var recommendation = service.getNextRecommendedTopic(7L);

        assertThat(recommendation.topicId()).isEqualTo(11L);
        assertThat(recommendation.subjectId()).isEqualTo(3L);
        assertThat(recommendation.topicTitle()).isEqualTo("Binary Search");
        assertThat(recommendation.reason()).contains("Continue where you left off");
    }


    @Test
    void topicProgressLookupIsScopedToTheAuthenticatedStudent() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        Topic topic = topic(11L, 3L, "Binary Search");
        Subject subject = subject(3L, "Data Structures");
        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic));
        when(subjectRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(subject));
        // The authenticated student is 9; another student's row must never be loaded.
        when(topicProgressRepository.findByUserIdAndTopicId(9L, 11L)).thenReturn(Optional.empty());
        when(learningResourceRepository.findByTopicIdOrderByDisplayOrderAsc(11L)).thenReturn(List.of());

        TopicDetailDTO result = service.getTopic(9L, 11L);

        assertThat(result.progressPercentage()).isZero();
        verify(topicProgressRepository).findByUserIdAndTopicId(9L, 11L);
        verify(topicProgressRepository).save(org.mockito.ArgumentMatchers.argThat(saved ->
                saved.getUserId().equals(9L) && saved.getTopicId().equals(11L)));
    }


    @Test
    void reopeningTopicRefreshesLastAccessedWithoutResettingExistingProgress() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        Topic topic = topic(11L, 3L, "Binary Search");
        Subject subject = subject(3L, "Data Structures");
        LocalDateTime originalStart = LocalDateTime.now().minusDays(2);
        TopicProgress existing = new TopicProgress();
        existing.setUserId(9L);
        existing.setTopicId(11L);
        existing.setStartedAt(originalStart);
        existing.setLastAccessedAt(originalStart);
        existing.setProgressPercentage(45);

        when(topicRepository.findByIdAndActiveTrue(11L)).thenReturn(Optional.of(topic));
        when(subjectRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(subject));
        when(topicProgressRepository.findByUserIdAndTopicId(9L, 11L)).thenReturn(Optional.of(existing));
        when(learningResourceRepository.findByTopicIdOrderByDisplayOrderAsc(11L)).thenReturn(List.of());

        TopicDetailDTO result = service.getTopic(9L, 11L);

        assertThat(existing.getStartedAt()).isEqualTo(originalStart);
        assertThat(existing.getLastAccessedAt()).isAfter(originalStart);
        assertThat(result.progressPercentage()).isEqualTo(45);
        verify(topicProgressRepository).save(existing);
    }


    @Test
    void inactiveOrUnknownTopicCannotBeOpened() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        when(topicRepository.findByIdAndActiveTrue(404L)).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.getTopic(9L, 404L))
                .isInstanceOf(com.studentos.common.ResourceNotFoundException.class)
                .hasMessageContaining("Topic not found");
    }

    private Topic topic(Long id, Long subjectId, String title) {
        Topic topic = new Topic();
        topic.setId(id);
        topic.setSubjectId(subjectId);
        topic.setTitle(title);
        topic.setDescription("Topic description");
        topic.setContent("Topic content");
        topic.setDifficulty(Topic.Difficulty.EASY);
        return topic;
    }

    private Subject subject(Long id, String name) {
        Subject subject = new Subject();
        subject.setId(id);
        subject.setName(name);
        subject.setDescription("Subject description");
        subject.setCode("DS");
        subject.setDifficulty(Subject.Difficulty.EASY);
        return subject;
    }
}

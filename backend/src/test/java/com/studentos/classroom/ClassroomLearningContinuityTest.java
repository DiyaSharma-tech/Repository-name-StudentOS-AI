package com.studentos.classroom;

import com.studentos.classroom.dto.TopicDetailDTO;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
        when(topicRepository.findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(List.of(3L)))
                .thenReturn(List.of(topic));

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

    @Test
    void subjectDetailLoadsAllStudentProgressInOneBulkLookup() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        Subject subject = subject(3L, "Data Structures");
        Topic completedTopic = topic(11L, 3L, "Binary Search");
        Topic nextTopic = topic(12L, 3L, "Trees");
        TopicProgress completed = new TopicProgress();
        completed.setUserId(7L);
        completed.setTopicId(11L);
        completed.setCompleted(true);
        completed.setProgressPercentage(100);

        when(subjectRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.of(subject));
        when(topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(3L))
                .thenReturn(List.of(completedTopic, nextTopic));
        when(topicProgressRepository.findByUserIdAndTopicIdIn(7L, List.of(11L, 12L)))
                .thenReturn(List.of(completed));

        var result = service.getSubject(7L, 3L);

        assertThat(result.completedTopics()).isEqualTo(1);
        assertThat(result.totalTopics()).isEqualTo(2);
        assertThat(result.topics()).hasSize(2);
        assertThat(result.topics().get(0).completed()).isTrue();
        assertThat(result.topics().get(1).completed()).isFalse();
        verify(topicProgressRepository).findByUserIdAndTopicIdIn(7L, List.of(11L, 12L));
        verify(topicProgressRepository, never()).findByUserIdAndTopicId(anyLong(), anyLong());
    }


    @Test
    void recommendationPrioritizesFirstIncompleteTopicInWeakSubject() {
        ClassroomRecommendationService service = new ClassroomRecommendationService(
                subjectRepository, topicRepository, topicProgressRepository, profileRepository);
        Subject dataStructures = subject(3L, "Data Structures");
        Subject databases = subject(4L, "Database Systems");
        Topic dsTopic = topic(11L, 3L, "Binary Search");
        Topic dbTopic = topic(21L, 4L, "SQL Joins");
        StudentProfile profile = new StudentProfile();
        profile.setWeakSubjects(List.of("database"));

        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc())
                .thenReturn(List.of(dataStructures, databases));
        when(topicRepository.findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(List.of(3L, 4L)))
                .thenReturn(List.of(dsTopic, dbTopic));
        when(topicProgressRepository.findCompletedActiveTopicIdsByUserId(7L)).thenReturn(List.of());
        when(topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(7L))
                .thenReturn(Optional.empty());
        when(profileRepository.findByUserId(7L)).thenReturn(Optional.of(profile));

        var recommendation = service.getNextRecommendedTopic(7L);

        assertThat(recommendation.topicId()).isEqualTo(21L);
        assertThat(recommendation.subjectName()).isEqualTo("Database Systems");
        assertThat(recommendation.reason()).contains("weak subject");
        verify(topicRepository).findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(List.of(3L, 4L));
    }

    @Test
    void recommendationHandlesNullSubjectDescriptionAndNullWeakSubjectEntries() {
        ClassroomRecommendationService service = new ClassroomRecommendationService(
                subjectRepository, topicRepository, topicProgressRepository, profileRepository);
        Subject databases = subject(4L, "Database Systems");
        databases.setDescription(null);
        Topic dbTopic = topic(21L, 4L, "SQL Joins");
        StudentProfile profile = new StudentProfile();
        profile.setWeakSubjects(java.util.Arrays.asList(null, "database"));

        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(databases));
        when(topicRepository.findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(List.of(4L)))
                .thenReturn(List.of(dbTopic));
        when(topicProgressRepository.findCompletedActiveTopicIdsByUserId(7L)).thenReturn(List.of());
        when(topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(7L))
                .thenReturn(Optional.empty());
        when(profileRepository.findByUserId(7L)).thenReturn(Optional.of(profile));

        var recommendation = service.getNextRecommendedTopic(7L);

        assertThat(recommendation.topicId()).isEqualTo(21L);
        assertThat(recommendation.reason()).contains("weak subject");
    }

    @Test
    void recommendationReturnsAllCaughtUpWhenEveryTopicIsCompleted() {
        ClassroomRecommendationService service = new ClassroomRecommendationService(
                subjectRepository, topicRepository, topicProgressRepository, profileRepository);
        Subject subject = subject(3L, "Data Structures");
        Topic topic = topic(11L, 3L, "Binary Search");

        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(subject));
        when(topicRepository.findBySubjectIdInAndActiveTrueOrderBySubjectIdAscDisplayOrderAsc(List.of(3L)))
                .thenReturn(List.of(topic));
        when(topicProgressRepository.findCompletedActiveTopicIdsByUserId(7L)).thenReturn(List.of(11L));
        when(topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(7L))
                .thenReturn(Optional.empty());

        var recommendation = service.getNextRecommendedTopic(7L);

        assertThat(recommendation.topicId()).isNull();
        assertThat(recommendation.reason()).contains("completed every available topic");
        verifyNoInteractions(profileRepository);
    }


    @Test
    void subjectSummariesLoadTopicCountsInOneBulkQuery() {
        ClassroomService service = new ClassroomService(
                subjectRepository, topicRepository, topicProgressRepository, learningResourceRepository);
        Subject dataStructures = subject(3L, "Data Structures");
        Subject databases = subject(4L, "Database Systems");
        when(subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc())
                .thenReturn(List.of(dataStructures, databases));
        when(topicRepository.findActiveTopicCountsBySubjectIds(List.of(3L, 4L)))
                .thenReturn(List.<Object[]>of(new Object[]{3L, 5L}, new Object[]{4L, 2L}));
        when(topicProgressRepository.findCompletedTopicCountsBySubjectId(7L))
                .thenReturn(List.<Object[]>of(new Object[]{3L, 2L}));

        var summaries = service.getSubjects(7L);

        assertThat(summaries).hasSize(2);
        assertThat(summaries.get(0).topicCount()).isEqualTo(5L);
        assertThat(summaries.get(0).completedTopics()).isEqualTo(2L);
        assertThat(summaries.get(1).topicCount()).isEqualTo(2L);
        assertThat(summaries.get(1).completedTopics()).isZero();
        verify(topicRepository).findActiveTopicCountsBySubjectIds(List.of(3L, 4L));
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

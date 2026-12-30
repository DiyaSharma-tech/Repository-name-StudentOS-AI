package com.studentos.classroom;

import com.studentos.classroom.dto.ResourceDTO;
import com.studentos.classroom.dto.SubjectDetailDTO;
import com.studentos.classroom.dto.SubjectSummaryDTO;
import com.studentos.classroom.dto.TopicDetailDTO;
import com.studentos.classroom.dto.TopicSummaryDTO;
import com.studentos.common.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Classroom catalog and authenticated-student progress.
 */
@Service
public class ClassroomService {

    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final LearningResourceRepository learningResourceRepository;

    public ClassroomService(SubjectRepository subjectRepository,
                            TopicRepository topicRepository,
                            TopicProgressRepository topicProgressRepository,
                            LearningResourceRepository learningResourceRepository) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.learningResourceRepository = learningResourceRepository;
    }

    @Transactional(readOnly = true)
    public List<SubjectSummaryDTO> getSubjects(Long userId) {
        List<Subject> subjects = subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc();
        if (subjects.isEmpty()) {
            return List.of();
        }
        List<Long> subjectIds = subjects.stream().map(Subject::getId).toList();
        Map<Long, Long> topicCounts = topicRepository.findActiveTopicCountsBySubjectIds(subjectIds).stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row[0]).longValue(),
                        row -> ((Number) row[1]).longValue()));
        Map<Long, Long> completedPerSubject = completedPerSubject(userId);
        return subjects.stream()
                .map(subject -> {
                    long total = topicCounts.getOrDefault(subject.getId(), 0L);
                    long completed = Math.min(completedPerSubject.getOrDefault(subject.getId(), 0L), total);
                    return new SubjectSummaryDTO(
                            subject.getId(), subject.getName(), subject.getCode(), subject.getDescription(),
                            subject.getIcon(), subject.getDifficulty().name(),
                            total, completed, percentage(completed, total));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public SubjectDetailDTO getSubject(Long userId, Long subjectId) {
        Subject subject = subjectRepository.findByIdAndActiveTrue(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
        List<Topic> topics = topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(subjectId);
        Map<Long, TopicProgress> progressByTopic = progressByTopic(userId, topics.stream()
                .map(Topic::getId).toList());
        long completed = topics.stream()
                .filter(t -> isCompleted(progressByTopic.get(t.getId())))
                .count();
        List<TopicSummaryDTO> topicDTOs = topics.stream()
                .map(t -> {
                    TopicProgress p = progressByTopic.get(t.getId());
                    return new TopicSummaryDTO(
                            t.getId(), t.getTitle(), t.getDescription(), t.getDifficulty().name(),
                            t.getEstimatedMinutes(), t.getDisplayOrder(),
                            isCompleted(p), p == null ? 0 : p.getProgressPercentage());
                })
                .toList();
        return new SubjectDetailDTO(
                subject.getId(), subject.getName(), subject.getCode(), subject.getDescription(),
                subject.getIcon(), subject.getDifficulty().name(),
                percentage(completed, topics.size()), completed, topics.size(), topicDTOs);
    }

    @Transactional
    public TopicDetailDTO getTopic(Long userId, Long topicId) {
        Topic topic = topicRepository.findByIdAndActiveTrue(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found"));
        Subject subject = subjectRepository.findByIdAndActiveTrue(topic.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));

        LocalDateTime now = LocalDateTime.now();
        TopicProgress progress = topicProgressRepository.findByUserIdAndTopicId(userId, topicId)
                .orElseGet(() -> {
                    TopicProgress fresh = new TopicProgress();
                    fresh.setUserId(userId);
                    fresh.setTopicId(topicId);
                    fresh.setStartedAt(now);
                    return fresh;
                });
        if (progress.getStartedAt() == null) {
            progress.setStartedAt(now);
        }
        progress.setLastAccessedAt(now);
        topicProgressRepository.save(progress);

        List<ResourceDTO> resources = learningResourceRepository.findByTopicIdOrderByDisplayOrderAsc(topicId)
                .stream()
                .map(r -> new ResourceDTO(r.getId(), r.getTitle(), r.getType().name(), r.getUrl(), r.getDescription()))
                .toList();
        return new TopicDetailDTO(
                topic.getId(), topic.getTitle(), topic.getDescription(), topic.getContent(),
                topic.getDifficulty().name(), topic.getEstimatedMinutes(),
                subject.getId(), subject.getName(),
                isCompleted(progress), progress.getProgressPercentage(),
                resources);
    }

    private Map<Long, Long> completedPerSubject(Long userId) {
        return topicProgressRepository.findCompletedTopicCountsBySubjectId(userId).stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row[0]).longValue(),
                        row -> ((Number) row[1]).longValue()));
    }

    private Map<Long, TopicProgress> progressByTopic(Long userId, List<Long> topicIds) {
        if (topicIds.isEmpty()) {
            return Map.of();
        }
        return topicProgressRepository.findByUserIdAndTopicIdIn(userId, topicIds).stream()
                .collect(Collectors.toMap(TopicProgress::getTopicId, Function.identity()));
    }

    private boolean isCompleted(TopicProgress p) {
        return p != null && p.isCompleted();
    }

    private int percentage(long completed, long total) {
        if (total == 0) return 0;
        return (int) Math.round(completed * 100.0 / total);
    }
}

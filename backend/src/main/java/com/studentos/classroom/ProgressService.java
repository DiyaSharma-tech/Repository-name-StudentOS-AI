package com.studentos.classroom;

import com.studentos.achievement.AchievementService;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.classroom.dto.ClassroomSubjectProgressDTO;
import com.studentos.classroom.dto.TopicCompletionResultDTO;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.notification.EventNotificationService;
import com.studentos.xp.XpService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Write + aggregate side of classroom progress. Topic completion is a single
 * transaction: progress -> activity -> XP -> achievement. The XP award is
 * idempotent, so completing an already-completed topic never re-awards XP.
 */
@Service
public class ProgressService {

    private final TopicRepository topicRepository;
    private final SubjectRepository subjectRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final XpService xpService;
    private final AchievementService achievementService;
    private final UserRepository userRepository;
    private final EventNotificationService eventNotificationService;

    public ProgressService(TopicRepository topicRepository,
                           SubjectRepository subjectRepository,
                           TopicProgressRepository topicProgressRepository,
                           XpService xpService,
                           AchievementService achievementService,
                           UserRepository userRepository,
                           EventNotificationService eventNotificationService) {
        this.topicRepository = topicRepository;
        this.subjectRepository = subjectRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.xpService = xpService;
        this.achievementService = achievementService;
        this.userRepository = userRepository;
        this.eventNotificationService = eventNotificationService;
    }

    @Transactional
    public TopicCompletionResultDTO completeTopic(Long userId, Long topicId) {
        userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Topic topic = topicRepository.findByIdAndActiveTrue(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found"));

        TopicProgress progress = topicProgressRepository.findByUserIdAndTopicId(userId, topicId).orElseGet(() -> {
            TopicProgress fresh = new TopicProgress();
            fresh.setUserId(userId);
            fresh.setTopicId(topicId);
            fresh.setStartedAt(LocalDateTime.now());
            return fresh;
        });

        if (progress.isCompleted()) {
            // Idempotent: no duplicate XP, no duplicate activity.
            return new TopicCompletionResultDTO(topic.getId(), topic.getTitle(), true, true, 0);
        }

        LocalDateTime now = LocalDateTime.now();
        progress.setCompleted(true);
        progress.setProgressPercentage(100);
        progress.setCompletedAt(now);
        progress.setLastAccessedAt(now);
        if (progress.getStartedAt() == null) {
            progress.setStartedAt(now);
        }
        topicProgressRepository.save(progress);

        int xpEarned = xpService.awardTopicCompletion(userId, topicId, topic.getDifficulty());
        String subjectName = subjectRepository.findById(topic.getSubjectId())
                .map(Subject::getName)
                .orElse("Classroom");
        eventNotificationService.classroomTopicCompleted(userId, topicId, topic.getTitle() + " in " + subjectName, xpEarned);
        achievementService.evaluate(userId);

        return new TopicCompletionResultDTO(topic.getId(), topic.getTitle(), true, false, xpEarned);
    }

    @Transactional(readOnly = true)
    public ClassroomProgressDTO getOverallProgress(Long userId) {
        List<Subject> subjects = subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc();
        List<Topic> activeTopics = topicRepository.findAllByActiveTrueOrderBySubjectIdAscDisplayOrderAsc();
        java.util.Set<Long> completedIds = new java.util.HashSet<>(
                topicProgressRepository.findCompletedActiveTopicIdsByUserId(userId));
        Map<Long, Long> totalsBySubject = activeTopics.stream()
                .collect(Collectors.groupingBy(Topic::getSubjectId, Collectors.counting()));
        Map<Long, Long> completedBySubject = activeTopics.stream()
                .filter(topic -> completedIds.contains(topic.getId()))
                .collect(Collectors.groupingBy(Topic::getSubjectId, Collectors.counting()));
        long total = activeTopics.size();
        long completed = completedIds.size();
        List<ClassroomSubjectProgressDTO> perSubject = subjects.stream()
                .map(subject -> {
                    long sTotal = totalsBySubject.getOrDefault(subject.getId(), 0L);
                    long sCompleted = completedBySubject.getOrDefault(subject.getId(), 0L);
                    return new ClassroomSubjectProgressDTO(
                            subject.getId(), subject.getName(), sCompleted, sTotal,
                            percentage(sCompleted, sTotal));
                })
                .toList();
        return new ClassroomProgressDTO(percentage(completed, total), completed, total, perSubject);
    }

    @Transactional(readOnly = true)
    public List<ClassroomSubjectProgressDTO> getSubjectProgress(Long userId) {
        return getOverallProgress(userId).subjects();
    }

    @Transactional(readOnly = true)
    public Map<Long, TopicProgress> getProgressMapForTopics(Long userId, List<Long> topicIds) {
        if (topicIds.isEmpty()) return Map.of();
        return topicProgressRepository.findByUserIdAndTopicIdIn(userId, topicIds).stream()
                .collect(Collectors.toMap(TopicProgress::getTopicId, p -> p));
    }

    private int percentage(long completed, long total) {
        if (total == 0) return 0;
        return (int) Math.round(completed * 100.0 / total);
    }
}

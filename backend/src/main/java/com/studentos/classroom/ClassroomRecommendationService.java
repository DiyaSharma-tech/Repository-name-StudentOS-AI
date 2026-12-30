package com.studentos.classroom;

import com.studentos.classroom.dto.RecommendedTopicDTO;
import com.studentos.profile.StudentProfile;
import com.studentos.profile.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deterministic classroom recommendation (no external AI yet).
 * Weak subjects take priority; otherwise choose the first incomplete topic
 * in the first active subject. All topics and completion state are batch-loaded.
 */
@Service
public class ClassroomRecommendationService {

    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final TopicProgressRepository topicProgressRepository;
    private final ProfileRepository profileRepository;

    public ClassroomRecommendationService(SubjectRepository subjectRepository,
                                          TopicRepository topicRepository,
                                          TopicProgressRepository topicProgressRepository,
                                          ProfileRepository profileRepository) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public RecommendedTopicDTO getNextRecommendedTopic(Long userId) {
        List<Subject> subjects = subjectRepository.findAllByActiveTrueOrderByDisplayOrderAsc();
        List<Topic> allTopics = topicRepository.findAllByActiveTrueOrderBySubjectIdAscDisplayOrderAsc();
        if (subjects.isEmpty() || allTopics.isEmpty()) {
            return completedMessage();
        }

        Map<Long, List<Topic>> topicsBySubject = allTopics.stream()
                .collect(Collectors.groupingBy(Topic::getSubjectId));
        Set<Long> completedTopicIds = topicProgressRepository.findCompletedActiveTopicIdsByUserId(userId).stream()
                .collect(Collectors.toSet());

        List<Subject> candidates = subjects.stream()
                .filter(subject -> topicsBySubject.getOrDefault(subject.getId(), List.of()).stream()
                        .anyMatch(topic -> !completedTopicIds.contains(topic.getId())))
                .toList();
        if (candidates.isEmpty()) {
            return completedMessage();
        }

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        List<String> weakSubjects = profile == null || profile.getWeakSubjects() == null
                ? List.of() : profile.getWeakSubjects();

        Subject weakMatch = candidates.stream()
                .filter(subject -> isWeakSubject(subject, weakSubjects))
                .findFirst()
                .orElse(null);

        if (weakMatch != null) {
            List<Topic> subjectTopics = topicsBySubject.get(weakMatch.getId());
            Topic topic = firstIncomplete(subjectTopics, completedTopicIds);
            return new RecommendedTopicDTO(
                    topic.getId(), weakMatch.getId(), weakMatch.getName(), topic.getTitle(),
                    "You listed \"" + weakMatch.getName() + "\" as a weak subject. Strengthen it starting with \"" + topic.getTitle() + "\".");
        }

        Subject subject = candidates.get(0);
        List<Topic> subjectTopics = topicsBySubject.get(subject.getId());
        Topic topic = firstIncomplete(subjectTopics, completedTopicIds);
        long completed = subjectTopics.stream().filter(t -> completedTopicIds.contains(t.getId())).count();
        long total = subjectTopics.size();

        String reason = completed == 0
                ? "Start your learning journey with the first topic in " + subject.getName() + "."
                : "You completed " + completed + " of " + total + " topics in " + subject.getName()
                        + ". \"" + topic.getTitle() + "\" is the next topic in your learning path.";
        return new RecommendedTopicDTO(topic.getId(), subject.getId(), subject.getName(), topic.getTitle(), reason);
    }

    private RecommendedTopicDTO completedMessage() {
        return new RecommendedTopicDTO(null, null, null, null,
                "You have completed every available topic. New content is on the way.");
    }

    private Topic firstIncomplete(List<Topic> topics, Set<Long> completedTopicIds) {
        return topics.stream()
                .filter(topic -> !completedTopicIds.contains(topic.getId()))
                .findFirst()
                .orElseThrow();
    }

    private boolean isWeakSubject(Subject subject, List<String> weakSubjects) {
        String subjectKey = (subject.getName() + " " + subject.getDescription()).toLowerCase(Locale.ROOT);
        return weakSubjects.stream()
                .filter(w -> w != null)
                .map(w -> w.toLowerCase(Locale.ROOT))
                .anyMatch(subjectKey::contains);
    }
}

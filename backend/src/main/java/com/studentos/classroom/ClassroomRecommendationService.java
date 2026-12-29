package com.studentos.classroom;

import com.studentos.classroom.dto.RecommendedTopicDTO;
import com.studentos.profile.StudentProfile;
import com.studentos.profile.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deterministic classroom recommendation.
 *
 * Priority:
 *  1. Resume the most recently accessed incomplete topic.
 *  2. Otherwise prioritize an incomplete topic in a weak subject.
 *  3. Otherwise follow the first incomplete topic in display order.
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
        Set<Long> completedTopicIds = topicProgressRepository.findCompletedActiveTopicIdsByUserId(userId).stream()
                .collect(Collectors.toSet());

        var lastAccessed = topicProgressRepository
                .findFirstByUserIdAndCompletedFalseAndLastAccessedAtIsNotNullOrderByLastAccessedAtDesc(userId);
        if (lastAccessed.isPresent()) {
            Topic resumeTopic = topicRepository.findByIdAndActiveTrue(lastAccessed.get().getTopicId()).orElse(null);
            if (resumeTopic != null && !completedTopicIds.contains(resumeTopic.getId())) {
                Subject resumeSubject = subjectRepository.findByIdAndActiveTrue(resumeTopic.getSubjectId()).orElse(null);
                if (resumeSubject != null) {
                    return new RecommendedTopicDTO(
                            resumeTopic.getId(), resumeSubject.getId(), resumeSubject.getName(),
                            resumeTopic.getTitle(),
                            "Continue where you left off: " + resumeTopic.getTitle() + ".");
                }
            }
        }

        List<Subject> candidates = subjects.stream()
                .filter(subject -> topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(subject.getId())
                        .stream()
                        .anyMatch(topic -> !completedTopicIds.contains(topic.getId())))
                .toList();
        if (candidates.isEmpty()) {
            return new RecommendedTopicDTO(null, null, null, null,
                    "You have completed every available topic. New content is on the way.");
        }

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        List<String> weakSubjects = profile == null
                ? List.of()
                : profile.getWeakSubjects() == null ? List.of() : profile.getWeakSubjects();

        Subject weakMatch = candidates.stream()
                .filter(subject -> isWeakSubject(subject, weakSubjects))
                .findFirst()
                .orElse(null);

        if (weakMatch != null) {
            Topic topic = firstIncomplete(weakMatch, completedTopicIds);
            return new RecommendedTopicDTO(
                    topic.getId(), weakMatch.getId(), weakMatch.getName(), topic.getTitle(),
                    "You listed \"" + weakMatch.getName() + "\" as a weak subject. Strengthen it starting with \"" + topic.getTitle() + "\".");
        }

        Subject subject = candidates.get(0);
        Topic topic = firstIncomplete(subject, completedTopicIds);
        long completed = topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(subject.getId())
                .stream().filter(t -> completedTopicIds.contains(t.getId())).count();
        long total = topicRepository.countBySubjectIdAndActiveTrue(subject.getId());

        String reason = completed == 0
                ? "Start your learning journey with the first topic in " + subject.getName() + "."
                : "You completed " + completed + " of " + total + " topics in " + subject.getName()
                        + ". \"" + topic.getTitle() + "\" is the next topic in your learning path.";
        return new RecommendedTopicDTO(topic.getId(), subject.getId(), subject.getName(), topic.getTitle(), reason);
    }

    private Topic firstIncomplete(Subject subject, Set<Long> completedTopicIds) {
        return topicRepository.findBySubjectIdAndActiveTrueOrderByDisplayOrderAsc(subject.getId()).stream()
                .filter(topic -> !completedTopicIds.contains(topic.getId()))
                .findFirst()
                .orElseThrow();
    }

    private boolean isWeakSubject(Subject subject, List<String> weakSubjects) {
        String subjectKey = (subject.getName() + " " + subject.getDescription()).toLowerCase(Locale.ROOT);
        return weakSubjects.stream()
                .map(w -> w.toLowerCase(Locale.ROOT))
                .anyMatch(subjectKey::contains);
    }
}

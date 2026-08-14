package com.studentos.ai.context;

import com.studentos.activity.Activity;
import com.studentos.activity.ActivityRepository;
import com.studentos.achievement.Achievement;
import com.studentos.achievement.AchievementRepository;
import com.studentos.achievement.UserAchievementRepository;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.ProgressService;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.classroom.dto.ClassroomSubjectProgressDTO;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.coding.CodingTopicProgress;
import com.studentos.coding.CodingTopicProgressRepository;
import com.studentos.placement.PlacementReadiness;
import com.studentos.placement.PlacementService;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapRepository;
import com.studentos.resume.dto.ResumeAnalysisDTO;
import com.studentos.xp.XpTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Builds a fresh, complete picture of the student by reading the existing
 * modules - no calculations are duplicated here, only assembled.
 * Bean name is explicit to avoid clashing with the roadmap context
 * (com.studentos.aithics.StudentContextService).
 */
@Service("mentorStudentContextService")
public class StudentContextService {

    private static final long XP_PER_LEVEL = 250;

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ProgressService progressService;
    private final CodingProgressRepository codingProgressRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final CodingTopicProgressRepository codingTopicProgressRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository roadmapMilestoneRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final PlacementService placementService;
    private final com.studentos.interview.service.InterviewAnalyticsService interviewAnalyticsService;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final ActivityRepository activityRepository;

    public StudentContextService(UserRepository userRepository,
                                 ProfileRepository profileRepository,
                                 ProgressService progressService,
                                 CodingProgressRepository codingProgressRepository,
                                 CodingSubmissionRepository codingSubmissionRepository,
                                 CodingTopicProgressRepository codingTopicProgressRepository,
                                 XpTransactionRepository xpTransactionRepository,
                                 RoadmapRepository roadmapRepository,
                                 RoadmapMilestoneRepository roadmapMilestoneRepository,
                                 ResumeRepository resumeRepository,
                                 ResumeAnalysisRepository resumeAnalysisRepository,
                                 PlacementService placementService,
                                 com.studentos.interview.service.InterviewAnalyticsService interviewAnalyticsService,
                                 AchievementRepository achievementRepository,
                                 UserAchievementRepository userAchievementRepository,
                                 ActivityRepository activityRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.progressService = progressService;
        this.codingProgressRepository = codingProgressRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.codingTopicProgressRepository = codingTopicProgressRepository;
        this.xpTransactionRepository = xpTransactionRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapMilestoneRepository = roadmapMilestoneRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.placementService = placementService;
        this.interviewAnalyticsService = interviewAnalyticsService;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.activityRepository = activityRepository;
    }

    @Transactional(readOnly = true)
    public StudentAIContext build(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);

        StudentAIContext.ProfileInfo profileInfo = profile == null
                ? new StudentAIContext.ProfileInfo(user == null ? null : user.getName(), null, null, null, null, null,
                null, List.of(), List.of(), List.of(), List.of())
                : new StudentAIContext.ProfileInfo(
                user == null ? null : user.getName(),
                profile.getCareerGoal(), profile.getDreamCompany(),
                profile.getCollege(), profile.getDepartment(), profile.getBranch(), profile.getSemester(),
                strList(profile.getSkills()), strList(profile.getInterests()),
                strList(profile.getFavoriteSubjects()), strList(profile.getWeakSubjects()));

        ClassroomProgressDTO classroom = progressService.getOverallProgress(userId);
        List<StudentAIContext.SubjectInfo> subjects = classroom.subjects().stream()
                .map(s -> new StudentAIContext.SubjectInfo(s.subjectName(), s.progressPercentage(),
                        s.completedTopics(), s.totalTopics()))
                .toList();

        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        long attempted = codingSubmissionRepository.countAttemptedByUserId(userId);
        long xp = xpTransactionRepository.sumAmountByUserId(userId);
        int level = (int) (xp / XP_PER_LEVEL) + 1;
        int streak = codingProgressRepository.findByUserId(userId)
                .map(CodingProgress::getCurrentStreak)
                .orElse(0);
        List<CodingTopicProgress> topics = codingTopicProgressRepository.findByUserId(userId);
        List<StudentAIContext.TopicInfo> topicInfo = topics.stream()
                .sorted(Comparator.comparingInt(CodingTopicProgress::getSolvedCount))
                .map(t -> new StudentAIContext.TopicInfo(t.getTopic().name(), t.getSolvedCount()))
                .toList();

        Roadmap roadmap = roadmapRepository.findFirstByUserIdOrderByCreatedAtAsc(userId).orElse(null);
        StudentAIContext.RoadmapInfo roadmapInfo = buildRoadmapInfo(roadmap, roadmapMilestoneRepository);

        Resume resume = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).orElse(null);
        StudentAIContext.ResumeInfo resumeInfo = buildResumeInfo(resume, resumeAnalysisRepository);

        PlacementReadiness placement = placementService.getForUser(userId).orElse(null);
        StudentAIContext.PlacementInfo placementInfo = placement == null
                ? new StudentAIContext.PlacementInfo(false, null, null, null, null, null, null)
                : new StudentAIContext.PlacementInfo(true, placement.getOverall(), placement.getDsa(),
                placement.getCoreCs(), placement.getResumeScore(), placement.getInterview(),
                placement.getCommunication());

        com.studentos.interview.dto.InterviewAnalyticsDTO interviewAnalytics =
                interviewAnalyticsService.getAnalytics(userId);
        StudentAIContext.InterviewInfo interviewInfo = interviewAnalytics.interviewCount() == 0
                ? new StudentAIContext.InterviewInfo(false, 0, null, null, null, interviewAnalytics.summaryNote())
                : new StudentAIContext.InterviewInfo(true, interviewAnalytics.interviewCount(),
                interviewAnalytics.averageScore(), interviewAnalytics.latestScore(),
                interviewAnalytics.highestScore(), interviewAnalytics.summaryNote());

        Map<Long, Achievement> achievementsById = achievementRepository.findAll().stream()
                .collect(Collectors.toMap(Achievement::getId, Function.identity()));
        List<StudentAIContext.AchievementInfo> achievements = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDesc(userId).stream()
                .map(ua -> {
                    Achievement a = achievementsById.get(ua.getAchievementId());
                    return a == null ? null
                            : new StudentAIContext.AchievementInfo(a.getTitle(), a.getDescription(), a.getIcon());
                })
                .filter(java.util.Objects::nonNull)
                .limit(10)
                .toList();

        List<StudentAIContext.ActivityInfo> activities = activityRepository
                .findTop5ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(a -> new StudentAIContext.ActivityInfo(a.getActivityType(), a.getDescription()))
                .toList();

        return new StudentAIContext(profileInfo, new StudentAIContext.ClassroomInfo(
                classroom.overallProgress(), classroom.completedTopics(), classroom.totalTopics(), subjects),
                new StudentAIContext.CodingInfo(solved, attempted, xp, level, streak, topicInfo),
                roadmapInfo, resumeInfo, placementInfo, interviewInfo, achievements, activities);
    }

    private static StudentAIContext.RoadmapInfo buildRoadmapInfo(Roadmap roadmap,
                                                                  RoadmapMilestoneRepository milestoneRepository) {
        if (roadmap == null) {
            return new StudentAIContext.RoadmapInfo(false, null, 0, 0, 0, null, null, null);
        }
        List<RoadmapMilestone> milestones =
                milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        long completed = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.COMPLETED)
                .count();
        int overall = milestones.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / milestones.size());
        RoadmapMilestone current = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.IN_PROGRESS)
                .findFirst()
                .orElse(null);
        RoadmapMilestone next = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.AVAILABLE)
                .findFirst()
                .orElse(null);
        return new StudentAIContext.RoadmapInfo(true, roadmap.getName(), overall, completed, milestones.size(),
                current == null ? null : current.getTitle(),
                current == null ? null : current.getStatus().name(),
                next == null ? null : next.getTitle());
    }

    private static StudentAIContext.ResumeInfo buildResumeInfo(Resume resume,
                                                                ResumeAnalysisRepository analysisRepository) {
        if (resume == null) {
            return new StudentAIContext.ResumeInfo(false, null, null, null, List.of(), List.of());
        }
        ResumeAnalysis latest = analysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId())
                .orElse(null);
        return new StudentAIContext.ResumeInfo(true, resume.getStatus().name(), resume.getScore(),
                resume.getAtsScore(),
                latest == null ? List.of() : ResumeAnalysisDTO.parseList(latest.getMissingSkills()),
                latest == null ? List.of() : ResumeAnalysisDTO.parseList(latest.getMatchedKeywords()));
    }

    private static List<String> strList(List<String> values) {
        return values == null ? List.of() : new ArrayList<>(values);
    }
}

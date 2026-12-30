package com.studentos.dashboard;

import com.studentos.achievement.Achievement;
import com.studentos.achievement.AchievementRepository;
import com.studentos.achievement.UserAchievement;
import com.studentos.achievement.UserAchievementRepository;
import com.studentos.activity.Activity;
import com.studentos.activity.ActivityRepository;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.dashboard.dto.AchievementSummaryDTO;
import com.studentos.dashboard.dto.ActivityDTO;
import com.studentos.dashboard.dto.CodingProgressDTO;
import com.studentos.dashboard.dto.DashboardResponseDTO;
import com.studentos.dashboard.dto.LearningProgressDTO;
import com.studentos.dashboard.dto.PlacementReadinessDTO;
import com.studentos.dashboard.dto.RecommendationDTO;
import com.studentos.dashboard.dto.ResumeSummaryDTO;
import com.studentos.dashboard.dto.RoadmapMilestoneDTO;
import com.studentos.dashboard.dto.RoadmapProgressDTO;
import com.studentos.dashboard.dto.StudentSummaryDTO;
import com.studentos.dashboard.dto.SubjectProgressDTO;
import com.studentos.classroom.ProgressService;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.classroom.dto.ClassroomSubjectProgressDTO;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.dashboard.dto.AchievementSummaryDTO;
import com.studentos.dashboard.dto.ActivityDTO;
import com.studentos.dashboard.dto.CodingProgressDTO;
import com.studentos.dashboard.dto.DashboardResponseDTO;
import com.studentos.dashboard.dto.LearningProgressDTO;
import com.studentos.dashboard.dto.PlacementReadinessDTO;
import com.studentos.dashboard.dto.RecommendationDTO;
import com.studentos.dashboard.dto.ResumeSummaryDTO;
import com.studentos.dashboard.dto.RoadmapMilestoneDTO;
import com.studentos.dashboard.dto.RoadmapProgressDTO;
import com.studentos.dashboard.dto.StudentSummaryDTO;
import com.studentos.dashboard.dto.SubjectProgressDTO;
import com.studentos.placement.PlacementReadiness;
import com.studentos.placement.PlacementService;
import com.studentos.profile.StudentProfile;
import com.studentos.profile.ProfileRepository;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapRepository;
import com.studentos.xp.XpTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final long XP_PER_LEVEL = 250;

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ProgressService progressService;
    private final CodingProgressRepository codingProgressRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository roadmapMilestoneRepository;
    private final ResumeRepository resumeRepository;
    private final PlacementService placementService;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final ActivityRepository activityRepository;
    private final RecommendationService recommendationService;
    private final com.studentos.resume.ResumeAnalysisRepository resumeAnalysisRepository;
    private final com.studentos.opportunity.OpportunityRecommendationService opportunityRecommendationService;

    public DashboardService(UserRepository userRepository,
                            ProfileRepository profileRepository,
                            ProgressService progressService,
                            CodingProgressRepository codingProgressRepository,
                            CodingSubmissionRepository codingSubmissionRepository,
                            XpTransactionRepository xpTransactionRepository,
                            RoadmapRepository roadmapRepository,
                            RoadmapMilestoneRepository roadmapMilestoneRepository,
                            ResumeRepository resumeRepository,
                            PlacementService placementService,
                            AchievementRepository achievementRepository,
                            UserAchievementRepository userAchievementRepository,
                            ActivityRepository activityRepository,
                            @org.springframework.beans.factory.annotation.Qualifier("dashboardRecommendationService") RecommendationService recommendationService,
                            com.studentos.resume.ResumeAnalysisRepository resumeAnalysisRepository,
                            com.studentos.opportunity.OpportunityRecommendationService opportunityRecommendationService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.progressService = progressService;
        this.codingProgressRepository = codingProgressRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.xpTransactionRepository = xpTransactionRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapMilestoneRepository = roadmapMilestoneRepository;
        this.resumeRepository = resumeRepository;
        this.placementService = placementService;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.activityRepository = activityRepository;
        this.recommendationService = recommendationService;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.opportunityRecommendationService = opportunityRecommendationService;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO getDashboard(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        StudentSummaryDTO student = toStudentSummary(user, profile);

        ResumeSummaryDTO resume = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(this::toResumeSummary)
                .orElseGet(ResumeSummaryDTO::empty);

        LearningProgressDTO learning = buildLearning(userId);

        CodingProgressDTO coding = buildCoding(userId);

        RoadmapProgressDTO roadmap = buildRoadmap(userId);

        PlacementReadinessDTO placement = placementService.getForUser(userId)
                .map(this::toPlacement)
                .orElseGet(PlacementReadinessDTO::empty);

        List<AchievementSummaryDTO> achievements = buildAchievements(userId);

        List<ActivityDTO> recentActivity = activityRepository.findTop5ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toActivity)
                .toList();

        List<RecommendationDTO> recommendations = recommendationService.build(
                profile, roadmap, learning.subjects(), coding.problemsSolved(), resume, placement);

        List<com.studentos.opportunity.dto.RecommendationDTO> topOpportunities =
                opportunityRecommendationService.recommend(userId, 3);

        return new DashboardResponseDTO(
                student, resume, learning, coding, roadmap, placement, achievements, recentActivity,
                recommendations, topOpportunities);
    }

    private StudentSummaryDTO toStudentSummary(User user, StudentProfile profile) {
        if (profile == null) {
            return new StudentSummaryDTO(user.getId(), user.getName(), user.getEmail(), null, null, null, null, null);
        }
        return new StudentSummaryDTO(
                user.getId(), user.getName(), user.getEmail(),
                profile.getCareerGoal(), profile.getDreamCompany(),
                profile.getCollege(), profile.getBranch(), profile.getSemester());
    }

    private ResumeSummaryDTO toResumeSummary(Resume resume) {
        boolean available = resume.getStatus() == Resume.Status.ANALYZED;
        List<String> missingSkills = resumeAnalysisRepository
                .findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId())
                .map(a -> com.studentos.resume.dto.ResumeAnalysisDTO.parseList(a.getMissingSkills()))
                .orElseGet(List::of);
        List<String> topMissing = missingSkills.size() > 5 ? missingSkills.subList(0, 5) : missingSkills;
        return new ResumeSummaryDTO(available, available ? resume.getScore() : null,
                available ? resume.getAtsScore() : null, resume.getStatus().name(), topMissing);
    }

    /**
     * Learning progress is the single classroom calculation, shared with the
     * /api/classroom/progress endpoint so dashboard and classroom pages always agree.
     */
    private LearningProgressDTO buildLearning(Long userId) {
        ClassroomProgressDTO classroom = progressService.getOverallProgress(userId);
        List<SubjectProgressDTO> subjects = classroom.subjects().stream()
                .map(s -> new SubjectProgressDTO(s.subjectName(), s.progressPercentage()))
                .toList();
        return new LearningProgressDTO(
                classroom.overallProgress(), classroom.completedTopics(), classroom.totalTopics(), subjects);
    }

    private CodingProgressDTO buildCoding(Long userId) {
        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        long attempted = codingSubmissionRepository.countAttemptedByUserId(userId);
        long xp = xpTransactionRepository.sumAmountByUserId(userId);
        int level = (int) (xp / XP_PER_LEVEL) + 1;
        int streak = codingProgressRepository.findByUserId(userId)
                .map(CodingProgress::getCurrentStreak)
                .orElse(0);
        return new CodingProgressDTO(solved, attempted, xp, level, streak);
    }

    private RoadmapProgressDTO buildRoadmap(Long userId) {
        Optional<Roadmap> roadmapOpt = roadmapRepository.findFirstByUserIdOrderByCreatedAtAsc(userId);
        if (roadmapOpt.isEmpty()) {
            return RoadmapProgressDTO.empty();
        }
        Roadmap roadmap = roadmapOpt.get();
        List<RoadmapMilestone> milestones =
                roadmapMilestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        long completed = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.COMPLETED)
                .count();
        int overall = milestones.isEmpty() ? 0 : (int) Math.round(completed * 100.0 / milestones.size());
        RoadmapMilestoneDTO current = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.IN_PROGRESS)
                .findFirst()
                .map(this::toMilestone)
                .orElse(null);
        RoadmapMilestoneDTO next = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.PENDING)
                .findFirst()
                .map(this::toMilestone)
                .orElse(null);
        if (next == null) {
            next = milestones.stream()
                    .filter(m -> m.getStatus() == RoadmapMilestone.Status.AVAILABLE)
                    .findFirst()
                    .map(this::toMilestone)
                    .orElse(null);
        }
        List<RoadmapMilestoneDTO> all = milestones.stream().map(this::toMilestone).toList();
        return new RoadmapProgressDTO(true, roadmap.getName(), overall, completed,
                milestones.size(), current, next, all);
    }

    private RoadmapMilestoneDTO toMilestone(RoadmapMilestone m) {
        return new RoadmapMilestoneDTO(m.getId(), m.getTitle(), m.getStatus().name(), m.getSequence());
    }

    private PlacementReadinessDTO toPlacement(PlacementReadiness p) {
        return new PlacementReadinessDTO(true, p.getOverall(), p.getDsa(), p.getCoreCs(),
                p.getResumeScore(), p.getInterview(), p.getCommunication());
    }

    private List<AchievementSummaryDTO> buildAchievements(Long userId) {
        List<UserAchievement> unlocked = userAchievementRepository
                .findByUserIdOrderByUnlockedAtDesc(userId);
        if (unlocked.isEmpty()) {
            return List.of();
        }

        List<Long> achievementIds = unlocked.stream()
                .map(UserAchievement::getAchievementId)
                .distinct()
                .toList();
        Map<Long, Achievement> byId = achievementRepository.findAllById(achievementIds).stream()
                .collect(Collectors.toMap(Achievement::getId, Function.identity()));

        return unlocked.stream()
                .map(ua -> {
                    Achievement achievement = byId.get(ua.getAchievementId());
                    if (achievement == null) {
                        return null;
                    }
                    return new AchievementSummaryDTO(achievement.getTitle(), achievement.getDescription(),
                            achievement.getIcon(), ua.getUnlockedAt());
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private ActivityDTO toActivity(Activity a) {
        return new ActivityDTO(a.getActivityType(), a.getDescription(), a.getReferenceId(), a.getCreatedAt());
    }
}

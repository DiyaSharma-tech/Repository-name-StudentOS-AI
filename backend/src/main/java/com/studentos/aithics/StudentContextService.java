package com.studentos.aithics;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.classroom.ProgressService;
import com.studentos.classroom.dto.ClassroomProgressDTO;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.ResumeRepository;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapRepository;
import com.studentos.xp.XpTransactionRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class StudentContextService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ProgressService progressService;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final ResumeRepository resumeRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository roadmapMilestoneRepository;

    public StudentContextService(UserRepository userRepository,
                                 ProfileRepository profileRepository,
                                 ProgressService progressService,
                                 CodingSubmissionRepository codingSubmissionRepository,
                                 CodingProgressRepository codingProgressRepository,
                                 XpTransactionRepository xpTransactionRepository,
                                 ResumeRepository resumeRepository,
                                 RoadmapRepository roadmapRepository,
                                 RoadmapMilestoneRepository roadmapMilestoneRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.progressService = progressService;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.xpTransactionRepository = xpTransactionRepository;
        this.resumeRepository = resumeRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapMilestoneRepository = roadmapMilestoneRepository;
    }

    public StudentAIContext build(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);

        ClassroomProgressDTO classroom = progressService.getOverallProgress(userId);
        Map<String, Integer> subjectProgress = new LinkedHashMap<>();
        classroom.subjects().forEach(s -> subjectProgress.put(s.subjectName(), s.progressPercentage()));

        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        long attempted = codingSubmissionRepository.countAttemptedByUserId(userId);
        long xp = xpTransactionRepository.sumAmountByUserId(userId);
        int level = (int) (xp / 100) + 1;

        boolean resumeAvailable = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).isPresent();

        String currentRoadmapName = null;
        int currentRoadmapProgress = 0;
        Roadmap active = roadmapRepository.findFirstByUserIdAndStatusOrderByVersionDesc(userId, Roadmap.Status.ACTIVE)
                .orElse(null);
        if (active != null) {
            currentRoadmapName = active.getName();
            long total = roadmapMilestoneRepository.countByRoadmapId(active.getId());
            long completed = roadmapMilestoneRepository
                    .countByRoadmapIdAndStatus(active.getId(), RoadmapMilestone.Status.COMPLETED);
            currentRoadmapProgress = total == 0 ? 0 : (int) Math.round(completed * 100.0 / total);
        }

        return new StudentAIContext(
                user == null ? "Student" : user.getName(),
                profile == null ? null : profile.getCollege(),
                profile == null ? null : profile.getBranch(),
                profile == null ? null : profile.getSemester(),
                profile == null || profile.getSkills() == null ? java.util.List.of() : profile.getSkills(),
                profile == null || profile.getInterests() == null ? java.util.List.of() : profile.getInterests(),
                profile == null || profile.getFavoriteSubjects() == null ? java.util.List.of() : profile.getFavoriteSubjects(),
                profile == null || profile.getWeakSubjects() == null ? java.util.List.of() : profile.getWeakSubjects(),
                profile == null ? null : profile.getCareerGoal(),
                profile == null ? null : profile.getDreamCompany(),
                subjectProgress,
                classroom.overallProgress(),
                classroom.completedTopics(),
                classroom.totalTopics(),
                solved,
                attempted,
                xp,
                level,
                resumeAvailable,
                currentRoadmapName,
                currentRoadmapProgress);
    }
}

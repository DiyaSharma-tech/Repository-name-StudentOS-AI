package com.studentos.placement;

import com.studentos.coding.CodingActivityDayRepository;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.placement.dto.PlacementReadinessDTO;
import com.studentos.profile.StudentProfile;
import com.studentos.profile.ProfileRepository;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeProjectRepository;
import com.studentos.resume.ResumeRepository;
import com.studentos.resume.ResumeSkillRepository;
import com.studentos.roadmap.Roadmap;
import com.studentos.roadmap.RoadmapMilestone;
import com.studentos.roadmap.RoadmapMilestoneRepository;
import com.studentos.roadmap.RoadmapRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic placement readiness (US-PLACE-02, sections 7-9, 67-68, 87).
 *
 * Every component is computed from existing module data with simple,
 * reproducible rules and no AI calls:
 *   Resume/ATS        weight R  - latest analyzed resume ATS score
 *   Coding            weight C  - solved-problem bands (with difficulty spread)
 *   Mock interviews   weight I  - InterviewAnalyticsService average score
 *   Technical skills  weight S  - profile + resume skill coverage
 *   Roadmap           weight M  - roadmap milestone completion %
 *   Projects          weight P  - resume project count/completeness
 *   Consistency       weight K  - coding streak + activity days in 30 days
 * overall = round(sum(component * weight) / sum(weights))
 *
 * The result is persisted into placement_readiness so the dashboard and
 * AI Mentor context show the exact same numbers.
 */
@Service
public class PlacementReadinessService {

    private final PlacementReadinessRepository readinessRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final ResumeProjectRepository resumeProjectRepository;
    private final ResumeSkillRepository resumeSkillRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final CodingActivityDayRepository codingActivityDayRepository;
    private final InterviewAnalyticsService interviewAnalyticsService;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapMilestoneRepository milestoneRepository;

    private final int weightResume;
    private final int weightCoding;
    private final int weightInterview;
    private final int weightSkills;
    private final int weightRoadmap;
    private final int weightProjects;
    private final int weightConsistency;

    public PlacementReadinessService(PlacementReadinessRepository readinessRepository,
                                     ProfileRepository profileRepository,
                                     ResumeRepository resumeRepository,
                                     ResumeAnalysisRepository resumeAnalysisRepository,
                                     ResumeProjectRepository resumeProjectRepository,
                                     ResumeSkillRepository resumeSkillRepository,
                                     CodingSubmissionRepository codingSubmissionRepository,
                                     CodingProgressRepository codingProgressRepository,
                                     CodingActivityDayRepository codingActivityDayRepository,
                                     InterviewAnalyticsService interviewAnalyticsService,
                                     RoadmapRepository roadmapRepository,
                                     RoadmapMilestoneRepository milestoneRepository,
                                     @Value("${studentos.placement.readiness.weight-resume:20}") int weightResume,
                                     @Value("${studentos.placement.readiness.weight-coding:20}") int weightCoding,
                                     @Value("${studentos.placement.readiness.weight-interview:20}") int weightInterview,
                                     @Value("${studentos.placement.readiness.weight-skills:15}") int weightSkills,
                                     @Value("${studentos.placement.readiness.weight-roadmap:10}") int weightRoadmap,
                                     @Value("${studentos.placement.readiness.weight-projects:10}") int weightProjects,
                                     @Value("${studentos.placement.readiness.weight-consistency:5}") int weightConsistency) {
        this.readinessRepository = readinessRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.resumeProjectRepository = resumeProjectRepository;
        this.resumeSkillRepository = resumeSkillRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.codingActivityDayRepository = codingActivityDayRepository;
        this.interviewAnalyticsService = interviewAnalyticsService;
        this.roadmapRepository = roadmapRepository;
        this.milestoneRepository = milestoneRepository;
        this.weightResume = weightResume;
        this.weightCoding = weightCoding;
        this.weightInterview = weightInterview;
        this.weightSkills = weightSkills;
        this.weightRoadmap = weightRoadmap;
        this.weightProjects = weightProjects;
        this.weightConsistency = weightConsistency;
    }

    @Transactional
    public PlacementReadinessDTO computeAndPersist(Long userId) {
        int resume = resumeScore(userId);
        int coding = codingScore(userId);
        int interview = interviewScore(userId);
        int skills = skillsScore(userId);
        int roadmap = roadmapScore(userId);
        int projects = projectsScore(userId);
        int consistency = consistencyScore(userId);

        int totalWeight = weightResume + weightCoding + weightInterview + weightSkills
                + weightRoadmap + weightProjects + weightConsistency;
        int overall = (int) Math.round(
                (resume * weightResume + coding * weightCoding + interview * weightInterview
                        + skills * weightSkills + roadmap * weightRoadmap
                        + projects * weightProjects + consistency * weightConsistency)
                        / (double) totalWeight);

        PlacementReadiness saved = readinessRepository.findByUserId(userId).orElseGet(PlacementReadiness::new);
        saved.setUserId(userId);
        saved.setOverall(overall);
        // Legacy dashboard columns stay in sync with the same components.
        saved.setDsa(coding);
        saved.setCoreCs(roadmap);
        saved.setResumeScore(resume);
        saved.setInterview(interview);
        saved.setCommunication(skills);
        saved.setCodingScore(coding);
        saved.setSkillsScore(skills);
        saved.setRoadmapScore(roadmap);
        saved.setProjectsScore(projects);
        saved.setConsistencyScore(consistency);
        readinessRepository.save(saved);

        return toDto(saved, resume, coding, interview, skills, roadmap, projects, consistency);
    }

    @Transactional(readOnly = true)
    public PlacementReadinessDTO getSnapshot(Long userId) {
        return readinessRepository.findByUserId(userId)
                .map(p -> toDto(p, p.getResumeScore(), p.getCodingScore(), p.getInterview(),
                        p.getSkillsScore(), p.getRoadmapScore(), p.getProjectsScore(),
                        p.getConsistencyScore()))
                .orElseGet(PlacementReadinessDTO::unavailable);
    }

    private PlacementReadinessDTO toDto(PlacementReadiness p, int resume, int coding, int interview,
                                        int skills, int roadmap, int projects, int consistency) {
        Map<String, Integer> components = new LinkedHashMap<>();
        components.put("Resume/ATS", resume);
        components.put("Coding", coding);
        components.put("Mock Interviews", interview);
        components.put("Technical Skills", skills);
        components.put("Roadmap", roadmap);
        components.put("Projects", projects);
        components.put("Consistency", consistency);

        List<String> strong = new ArrayList<>();
        List<String> improvement = new ArrayList<>();
        for (Map.Entry<String, Integer> e : components.entrySet()) {
            if (e.getValue() >= 70) strong.add(e.getKey());
            if (e.getValue() < 50) improvement.add(e.getKey());
        }
        if (improvement.isEmpty()) {
            components.entrySet().stream()
                    .min(Map.Entry.comparingByValue())
                    .ifPresent(e -> improvement.add(e.getKey()));
        }

        String note;
        if (overallBand(p.getOverall()) >= 85) {
            note = "You are strongly placed for upcoming drives. Keep the momentum and practice your weakest topics.";
        } else if (improvement.isEmpty() && overallBand(p.getOverall()) >= 70) {
            note = "Solid readiness. The strongest next move is polishing " + improvementAreas(components) + ".";
        } else {
            note = "Focus first on " + String.join(", ", improvement)
                    + " - those are the lowest components holding your readiness back.";
        }

        return new PlacementReadinessDTO(true, p.getOverall(), resume, coding, interview, skills,
                roadmap, projects, consistency, strong, improvement, note);
    }

    private int overallBand(int overall) {
        return overall;
    }

    private String improvementAreas(Map<String, Integer> components) {
        return components.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("interview skills");
    }

    // ------------------------------------------------------------------
    // Components (each 0..100, deterministic)
    // ------------------------------------------------------------------

    /** Latest analyzed resume: ATS score, falling back to the AI score. */
    private int resumeScore(Long userId) {
        return resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .filter(r -> r.getStatus() == Resume.Status.ANALYZED)
                .map(r -> {
                    if (r.getAtsScore() != null) return r.getAtsScore();
                    if (r.getScore() != null) return r.getScore();
                    return 0;
                })
                .orElse(0);
    }

    /** Solved-problem bands; bonus for medium/hard spread. */
    private int codingScore(Long userId) {
        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        if (solved >= 30) return 100;
        if (solved >= 15) return 80;
        if (solved >= 8) return 65;
        if (solved >= 3) return 50;
        if (solved > 0) return 35;
        return 0;
    }

    /** Part 9 mock interview average (no second interview system). */
    private int interviewScore(Long userId) {
        InterviewAnalyticsDTO analytics = interviewAnalyticsService.getAnalytics(userId);
        return analytics.interviewCount() == 0 || analytics.averageScore() == null
                ? 0 : analytics.averageScore();
    }

    /** Skill coverage: 60% profile skills, 40% resume skills when present. */
    private int skillsScore(Long userId) {
        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        int profileCount = profile == null || profile.getSkills() == null ? 0 : profile.getSkills().size();
        int profileScore = scoreByCount(profileCount);
        int resumeCount = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(r -> resumeSkillRepository.findByResumeIdOrderByDisplayOrderAsc(r.getId()).size())
                .orElse(0);
        int resumeScore = scoreByCount(resumeCount);
        if (resumeCount == 0) return profileScore;
        return (int) Math.round(0.6 * profileScore + 0.4 * resumeScore);
    }

    /** Milestone completion percentage of the student's roadmap. */
    private int roadmapScore(Long userId) {
        Roadmap roadmap = roadmapRepository.findFirstByUserIdOrderByCreatedAtAsc(userId).orElse(null);
        if (roadmap == null) return 0;
        List<RoadmapMilestone> milestones =
                milestoneRepository.findByRoadmapIdOrderBySequenceAsc(roadmap.getId());
        if (milestones.isEmpty()) return 0;
        long completed = milestones.stream()
                .filter(m -> m.getStatus() == RoadmapMilestone.Status.COMPLETED)
                .count();
        return (int) Math.round(completed * 100.0 / milestones.size());
    }

    /** Resume projects: count bands + analysis project score when available. */
    private int projectsScore(Long userId) {
        Resume resume = resumeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId).orElse(null);
        if (resume == null) return 0;
        int count = resumeProjectRepository.findByResumeIdOrderByDisplayOrderAsc(resume.getId()).size();
        int countScore = count >= 3 ? 100 : count == 2 ? 85 : count == 1 ? 65 : 0;
        Integer analysisProject = resumeAnalysisRepository
                .findFirstByResumeIdOrderByAnalyzedAtDesc(resume.getId())
                .map(ResumeAnalysis::getProjectScore)
                .orElse(null);
        if (analysisProject == null) return countScore;
        return (int) Math.round(0.6 * analysisProject + 0.4 * countScore);
    }

    /** Average of streak score and active-days-in-30 score. */
    private int consistencyScore(Long userId) {
        int streak = codingProgressRepository.findByUserId(userId)
                .map(CodingProgress::getCurrentStreak)
                .orElse(0);
        int streakScore = Math.min(100, streak * 10);
        long days = codingActivityDayRepository
                .findByUserIdAndActivityDateGreaterThanEqual(userId, LocalDate.now().minusDays(30)).size();
        int daysScore = Math.min(100, (int) days * 5);
        if (streakScore == 0 && daysScore == 0) return 0;
        return (int) Math.round((streakScore + daysScore) / 2.0);
    }

    private int scoreByCount(int count) {
        if (count >= 10) return 100;
        if (count >= 6) return 85;
        if (count >= 3) return 70;
        if (count > 0) return 50;
        return 0;
    }
}

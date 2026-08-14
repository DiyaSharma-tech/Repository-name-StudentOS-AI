package com.studentos.recommendation;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.community.entity.CommunityMember;
import com.studentos.community.repository.CommunityMemberRepository;
import com.studentos.interview.dto.InterviewAnalyticsDTO;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.news.repository.SavedNewsRepository;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service("recommendationStudentContextService")
public class StudentContextService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final InterviewAnalyticsService interviewAnalyticsService;
    private final OpportunityApplicationRepository applicationRepository;
    private final SavedOpportunityRepository savedOpportunityRepository;
    private final SavedNewsRepository savedNewsRepository;
    private final CommunityMemberRepository communityMemberRepository;

    public StudentContextService(UserRepository userRepository,
                                 ProfileRepository profileRepository,
                                 ResumeRepository resumeRepository,
                                 ResumeAnalysisRepository resumeAnalysisRepository,
                                 CodingProgressRepository codingProgressRepository,
                                 InterviewAnalyticsService interviewAnalyticsService,
                                 OpportunityApplicationRepository applicationRepository,
                                 SavedOpportunityRepository savedOpportunityRepository,
                                 SavedNewsRepository savedNewsRepository,
                                 CommunityMemberRepository communityMemberRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.interviewAnalyticsService = interviewAnalyticsService;
        this.applicationRepository = applicationRepository;
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.savedNewsRepository = savedNewsRepository;
        this.communityMemberRepository = communityMemberRepository;
    }

    @Transactional(readOnly = true)
    public RecommendationDtos.StudentProfileContext buildContext(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        String name = user != null ? user.getName() : "Student";

        StudentProfile profile = profileRepository.findByUserId(userId).orElse(null);
        String careerGoal = (profile != null && profile.getCareerGoal() != null) ? profile.getCareerGoal().trim() : "";
        String dreamCompany = (profile != null && profile.getDreamCompany() != null) ? profile.getDreamCompany().trim() : "";
        String targetRole = inferTargetRole(careerGoal);

        Set<String> skills = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        Set<String> interests = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

        if (profile != null) {
            if (profile.getSkills() != null) skills.addAll(profile.getSkills());
            if (profile.getInterests() != null) interests.addAll(profile.getInterests());
        }

        List<Resume> resumes = resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        int resumeCount = resumes.size();
        Integer latestAtsScore = null;
        if (!resumes.isEmpty()) {
            Resume latest = resumes.get(0);
            latestAtsScore = resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(latest.getId())
                    .map(ResumeAnalysis::getOverallScore)
                    .orElse(null);
        }

        int solvedProblemsCount = codingProgressRepository.findByUserId(userId)
                .map(CodingProgress::getCurrentStreak)
                .orElse(0);

        InterviewAnalyticsDTO interviewAnalytics = interviewAnalyticsService.getAnalytics(userId);
        int completedInterviewsCount = interviewAnalytics != null ? (int) interviewAnalytics.completedInterviews() : 0;

        int activeApplicationsCount = applicationRepository.findByUserIdOrderByAppliedAtDesc(userId).size();
        int joinedCommunitiesCount = communityMemberRepository.findByUserIdAndStatus(userId, CommunityMember.Status.ACTIVE).size();
        int savedOpportunitiesCount = savedOpportunityRepository.findByUserIdOrderBySavedAtDesc(userId).size();
        int savedNewsCount = savedNewsRepository.findByUserIdOrderBySavedAtDesc(userId, PageRequest.of(0, 100)).getNumberOfElements();

        return new RecommendationDtos.StudentProfileContext(
                userId,
                name,
                targetRole,
                careerGoal,
                dreamCompany,
                skills,
                interests,
                resumeCount,
                latestAtsScore,
                solvedProblemsCount,
                completedInterviewsCount,
                activeApplicationsCount,
                joinedCommunitiesCount,
                savedOpportunitiesCount,
                savedNewsCount
        );
    }

    private String inferTargetRole(String careerGoal) {
        if (careerGoal == null || careerGoal.isBlank()) return "Software Engineer";
        String lower = careerGoal.toLowerCase(Locale.ROOT);
        if (lower.contains("backend") || lower.contains("java") || lower.contains("spring") || lower.contains("server")) {
            return "Backend Developer";
        }
        if (lower.contains("frontend") || lower.contains("react") || lower.contains("ui") || lower.contains("web")) {
            return "Frontend Developer";
        }
        if (lower.contains("full stack") || lower.contains("fullstack")) {
            return "Full Stack Developer";
        }
        if (lower.contains("data") || lower.contains("machine learning") || lower.contains("ai") || lower.contains("ml")) {
            return "AI/ML & Data Scientist";
        }
        if (lower.contains("cloud") || lower.contains("devops") || lower.contains("sre")) {
            return "DevOps & Cloud Engineer";
        }
        if (lower.contains("android") || lower.contains("ios") || lower.contains("mobile") || lower.contains("flutter")) {
            return "Mobile Application Developer";
        }
        return careerGoal;
    }
}

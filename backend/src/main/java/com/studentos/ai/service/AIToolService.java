package com.studentos.ai.service;

import com.studentos.ai.dto.AIActionConfirmResponse;
import com.studentos.classroom.ProgressService;
import com.studentos.coding.CodingProgress;
import com.studentos.coding.CodingProgressRepository;
import com.studentos.coding.CodingSubmissionRepository;
import com.studentos.community.CommunityService;
import com.studentos.community.dto.PostDTO;
import com.studentos.interview.service.InterviewAnalyticsService;
import com.studentos.news.NewsSearchService;
import com.studentos.news.dto.NewsArticleDTO;
import com.studentos.opportunity.OpportunityApplicationService;
import com.studentos.opportunity.OpportunitySearchService;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.dto.OpportunityFilterDTO;
import com.studentos.opportunity.entity.SavedOpportunity;
import com.studentos.opportunity.repository.SavedOpportunityRepository;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.PlacementReadiness;
import com.studentos.placement.PlacementService;
import com.studentos.placement.dto.NotificationDTO;
import com.studentos.profile.ProfileRepository;
import com.studentos.profile.StudentProfile;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeAnalysis;
import com.studentos.resume.ResumeAnalysisRepository;
import com.studentos.resume.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class AIToolService {

    private final ProfileRepository profileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisRepository resumeAnalysisRepository;
    private final CodingProgressRepository codingProgressRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final ProgressService classroomProgressService;
    private final InterviewAnalyticsService interviewAnalyticsService;
    private final OpportunitySearchService opportunitySearchService;
    private final OpportunityApplicationService opportunityApplicationService;
    private final SavedOpportunityRepository savedOpportunityRepository;
    private final NewsSearchService newsSearchService;
    private final CommunityService communityService;
    private final PlacementService placementService;
    private final PlacementNotificationService notificationService;
    private final com.studentos.recommendation.RecommendationService recommendationService;

    @org.springframework.beans.factory.annotation.Autowired
    public AIToolService(ProfileRepository profileRepository,
                         ResumeRepository resumeRepository,
                         ResumeAnalysisRepository resumeAnalysisRepository,
                         CodingProgressRepository codingProgressRepository,
                         CodingSubmissionRepository codingSubmissionRepository,
                         ProgressService classroomProgressService,
                         InterviewAnalyticsService interviewAnalyticsService,
                         OpportunitySearchService opportunitySearchService,
                         OpportunityApplicationService opportunityApplicationService,
                         SavedOpportunityRepository savedOpportunityRepository,
                         NewsSearchService newsSearchService,
                         CommunityService communityService,
                         PlacementService placementService,
                         PlacementNotificationService notificationService,
                         com.studentos.recommendation.RecommendationService recommendationService) {
        this.profileRepository = profileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisRepository = resumeAnalysisRepository;
        this.codingProgressRepository = codingProgressRepository;
        this.codingSubmissionRepository = codingSubmissionRepository;
        this.classroomProgressService = classroomProgressService;
        this.interviewAnalyticsService = interviewAnalyticsService;
        this.opportunitySearchService = opportunitySearchService;
        this.opportunityApplicationService = opportunityApplicationService;
        this.savedOpportunityRepository = savedOpportunityRepository;
        this.newsSearchService = newsSearchService;
        this.communityService = communityService;
        this.placementService = placementService;
        this.notificationService = notificationService;
        this.recommendationService = recommendationService;
    }

    public AIToolService(ProfileRepository profileRepository,
                         ResumeRepository resumeRepository,
                         ResumeAnalysisRepository resumeAnalysisRepository,
                         CodingProgressRepository codingProgressRepository,
                         CodingSubmissionRepository codingSubmissionRepository,
                         ProgressService classroomProgressService,
                         InterviewAnalyticsService interviewAnalyticsService,
                         OpportunitySearchService opportunitySearchService,
                         OpportunityApplicationService opportunityApplicationService,
                         SavedOpportunityRepository savedOpportunityRepository,
                         NewsSearchService newsSearchService,
                         CommunityService communityService,
                         PlacementService placementService,
                         PlacementNotificationService notificationService) {
        this(profileRepository, resumeRepository, resumeAnalysisRepository, codingProgressRepository, codingSubmissionRepository,
             classroomProgressService, interviewAnalyticsService, opportunitySearchService, opportunityApplicationService,
             savedOpportunityRepository, newsSearchService, communityService, placementService, notificationService, null);
    }

    // ------------------------------------------------------------------
    // Controlled Read Tools (Authenticated User Context)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Map<String, Object> getStudentProfile(Long userId) {
        StudentProfile p = profileRepository.findByUserId(userId).orElse(null);
        if (p == null) {
            return Map.of("status", "incomplete", "careerGoal", "Not set", "skills", List.of());
        }
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("college", p.getCollege() != null ? p.getCollege() : "Not specified");
        map.put("branch", p.getBranch() != null ? p.getBranch() : "Not specified");
        map.put("graduationYear", p.getGraduationYear() != null ? p.getGraduationYear() : "Not specified");
        map.put("careerGoal", p.getCareerGoal() != null ? p.getCareerGoal() : "Not set");
        map.put("dreamCompany", p.getDreamCompany() != null ? p.getDreamCompany() : "Not specified");
        map.put("skills", p.getSkills() != null ? p.getSkills() : List.of());
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getATSScore(Long userId) {
        List<Resume> list = resumeRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        if (list.isEmpty()) {
            return Map.of("hasResume", false, "atsScore", 0, "status", "No resume created yet");
        }
        Resume latest = list.get(0);
        ResumeAnalysis analysis = resumeAnalysisRepository.findFirstByResumeIdOrderByAnalyzedAtDesc(latest.getId()).orElse(null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("hasResume", true);
        map.put("resumeTitle", latest.getTitle());
        map.put("atsScore", analysis != null ? analysis.getAtsScore() : 0);
        map.put("feedback", analysis != null && analysis.getSuggestions() != null ? analysis.getSuggestions() : "Resume not yet analyzed");
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCodingSummary(Long userId) {
        CodingProgress prog = codingProgressRepository.findByUserId(userId).orElse(null);
        long solved = codingSubmissionRepository.countSolvedByUserId(userId);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("solvedCount", (int) solved);
        map.put("currentStreak", prog != null ? prog.getCurrentStreak() : 0);
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getInterviewSummary(Long userId) {
        try {
            var analytics = interviewAnalyticsService.getAnalytics(userId);
            return Map.of(
                    "totalInterviews", analytics.interviewCount(),
                    "averageScore", analytics.averageScore() != null ? analytics.averageScore() : 0,
                    "bestScore", analytics.highestScore() != null ? analytics.highestScore() : 0
            );
        } catch (Exception ex) {
            return Map.of("totalInterviews", 0L, "averageScore", 0, "bestScore", 0);
        }
    }

    @Transactional(readOnly = true)
    public List<OpportunityDTO> getOpportunities(Long userId, String query) {
        try {
            OpportunityFilterDTO filter = new OpportunityFilterDTO(
                    query, null, null, null, null, null, null, null, null, null, null, null, null, null, null, "DEADLINE", 0, 5
            );
            return opportunitySearchService.search(userId, filter).getContent();
        } catch (Exception ex) {
            return List.of();
        }
    }

    @Transactional(readOnly = true)
    public List<OpportunityApplicationDTO> getApplications(Long userId) {
        try {
            return opportunityApplicationService.listFor(userId, null, 0, 10).getContent();
        } catch (Exception ex) {
            return List.of();
        }
    }

    @Transactional(readOnly = true)
    public List<NewsArticleDTO> getNews(Long userId, String query) {
        try {
            return newsSearchService.searchNews(userId, query, null, null, null, null, null, null, null, 0, 5).getContent();
        } catch (Exception ex) {
            return List.of();
        }
    }

    @Transactional(readOnly = true)
    public List<PostDTO> getCommunityPosts(Long userId, String query) {
        try {
            return communityService.getFeed(userId, 0, 5, "latest", null).getContent();
        } catch (Exception ex) {
            return List.of();
        }
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlacementStatus(Long userId) {
        try {
            Optional<PlacementReadiness> opt = placementService.getForUser(userId);
            if (opt.isPresent()) {
                PlacementReadiness r = opt.get();
                return Map.of(
                        "readinessScore", r.getOverall(),
                        "status", "IN_PROGRESS"
                );
            }
            return Map.of("readinessScore", 0, "status", "IN_PROGRESS");
        } catch (Exception ex) {
            return Map.of("readinessScore", 0, "status", "IN_PROGRESS");
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationDTO> getNotifications(Long userId) {
        return notificationService.recentFor(userId);
    }

    @Transactional(readOnly = true)
    public Object getPersonalizedRecommendations(Long userId) {
        if (recommendationService == null) {
            return Collections.emptyMap();
        }
        return recommendationService.getUnifiedRecommendations(userId);
    }

    // ------------------------------------------------------------------
    // Consequential Action Execution (Requires 2-step user confirmation)
    // ------------------------------------------------------------------

    @Transactional
    public AIActionConfirmResponse executeConsequentialAction(Long userId, String actionType, Map<String, Object> payload) {
        if (actionType == null || actionType.isBlank()) {
            return new AIActionConfirmResponse(false, "UNKNOWN", "Invalid action type", null);
        }

        String cleanType = actionType.trim().toUpperCase(Locale.ROOT);
        Map<String, Object> safePayload = (payload != null) ? payload : Collections.emptyMap();

        try {
            switch (cleanType) {
                case "APPLY_OPPORTUNITY" -> {
                    Long oppId = extractLong(safePayload, "opportunityId");
                    if (oppId == null) return new AIActionConfirmResponse(false, cleanType, "Missing opportunity ID", null);
                    var app = opportunityApplicationService.apply(userId, oppId, new OpportunityApplicationService.ApplyRequest(
                            null, (String) safePayload.get("notes")
                    ));
                    return new AIActionConfirmResponse(true, cleanType, "Application submitted successfully!", app.applicationId());
                }
                case "SAVE_OPPORTUNITY" -> {
                    Long oppId = extractLong(safePayload, "opportunityId");
                    if (oppId == null) return new AIActionConfirmResponse(false, cleanType, "Missing opportunity ID", null);
                    if (!savedOpportunityRepository.existsByUserIdAndOpportunityId(userId, oppId)) {
                        SavedOpportunity saved = new SavedOpportunity();
                        saved.setUserId(userId);
                        saved.setOpportunityId(oppId);
                        savedOpportunityRepository.save(saved);
                    }
                    return new AIActionConfirmResponse(true, cleanType, "Opportunity saved to bookmarks!", oppId);
                }
                case "JOIN_COMMUNITY" -> {
                    Long commId = extractLong(safePayload, "communityId");
                    if (commId == null) return new AIActionConfirmResponse(false, cleanType, "Missing community ID", null);
                    communityService.join(userId, commId);
                    return new AIActionConfirmResponse(true, cleanType, "Successfully joined community!", commId);
                }
                case "SAVE_POST" -> {
                    Long postId = extractLong(safePayload, "postId");
                    if (postId == null) return new AIActionConfirmResponse(false, cleanType, "Missing post ID", null);
                    communityService.savePost(userId, postId);
                    return new AIActionConfirmResponse(true, cleanType, "Discussion post saved!", postId);
                }
                case "UPDATE_CAREER_GOAL" -> {
                    String goal = (String) safePayload.get("careerGoal");
                    if (goal == null || goal.isBlank()) return new AIActionConfirmResponse(false, cleanType, "Missing career goal text", null);
                    StudentProfile p = profileRepository.findByUserId(userId).orElse(null);
                    if (p != null) {
                        p.setCareerGoal(goal.trim());
                        profileRepository.save(p);
                    }
                    return new AIActionConfirmResponse(true, cleanType, "Career goal updated to: " + goal.trim(), userId);
                }
                default -> {
                    return new AIActionConfirmResponse(false, cleanType, "Unsupported consequential action: " + cleanType, null);
                }
            }
        } catch (Exception ex) {
            return new AIActionConfirmResponse(false, cleanType, "Action execution failed: " + ex.getMessage(), null);
        }
    }

    private Long extractLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof Number n) return n.longValue();
        if (val instanceof String s) {
            try { return Long.parseLong(s.trim()); } catch (Exception ignored) {}
        }
        return null;
    }
}

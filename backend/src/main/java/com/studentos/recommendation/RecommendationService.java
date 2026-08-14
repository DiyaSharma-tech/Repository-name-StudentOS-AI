package com.studentos.recommendation;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.community.CommunityRecommendationService;
import com.studentos.community.dto.CommunityRecommendationDTO;
import com.studentos.news.NewsRecommendationService;
import com.studentos.news.dto.RecommendedNewsDTO;
import com.studentos.opportunity.OpportunitySearchService;
import com.studentos.opportunity.dto.OpportunityDTO;
import com.studentos.opportunity.dto.OpportunityFilterDTO;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@org.springframework.context.annotation.Primary
@Service("recommendationService")
public class RecommendationService {

    private final StudentContextService studentContextService;
    private final SkillGapEngine skillGapEngine;
    private final OpportunitySearchService opportunitySearchService;
    private final OpportunityApplicationRepository applicationRepository;
    private final NewsRecommendationService newsRecommendationService;
    private final CommunityRecommendationService communityRecommendationService;
    private final RecommendationRepository recommendationRepository;
    private final RecommendationFeedbackRepository feedbackRepository;
    private final UserRepository userRepository;

    public RecommendationService(@org.springframework.beans.factory.annotation.Qualifier("recommendationStudentContextService") StudentContextService studentContextService,
                                 SkillGapEngine skillGapEngine,
                                 OpportunitySearchService opportunitySearchService,
                                 OpportunityApplicationRepository applicationRepository,
                                 NewsRecommendationService newsRecommendationService,
                                 CommunityRecommendationService communityRecommendationService,
                                 RecommendationRepository recommendationRepository,
                                 RecommendationFeedbackRepository feedbackRepository,
                                 UserRepository userRepository) {
        this.studentContextService = studentContextService;
        this.skillGapEngine = skillGapEngine;
        this.opportunitySearchService = opportunitySearchService;
        this.applicationRepository = applicationRepository;
        this.newsRecommendationService = newsRecommendationService;
        this.communityRecommendationService = communityRecommendationService;
        this.recommendationRepository = recommendationRepository;
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public RecommendationDtos.UnifiedRecommendationResponse getUnifiedRecommendations(Long userId) {
        RecommendationDtos.StudentProfileContext context = studentContextService.buildContext(userId);
        List<RecommendationDtos.RecommendationView> opportunities = getOpportunityRecommendations(userId, 5);
        List<RecommendationDtos.RecommendationView> skills = getSkillRecommendations(userId);
        List<RecommendationDtos.RecommendationView> news = getNewsRecommendations(userId, 4);
        List<RecommendationDtos.RecommendationView> communities = getCommunityRecommendations(userId, 4);
        RecommendationDtos.DailyPlanView dailyPlan = getDailyRecommendations(userId);
        List<RecommendationDtos.SkillGapView> skillGaps = skillGapEngine.analyzeGaps(context.skills(), context.targetRole());

        return new RecommendationDtos.UnifiedRecommendationResponse(
                context,
                opportunities,
                skills,
                news,
                communities,
                dailyPlan,
                skillGaps
        );
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationView> getOpportunityRecommendations(Long userId, int limit) {
        int boundedLimit = Math.min(Math.max(1, limit), 20);
        List<OpportunityDTO> searchResults = opportunitySearchService.search(userId, new OpportunityFilterDTO(
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, "deadline", 0, 50
        )).getContent();

        List<RecommendationDtos.RecommendationView> list = new ArrayList<>();
        for (OpportunityDTO opp : searchResults) {
            if (opp.deadlinePassed() || (opp.applicationDeadline() != null && opp.applicationDeadline().isBefore(LocalDateTime.now()))) {
                continue;
            }
            if (opp.applied() || applicationRepository.existsByUserIdAndOpportunityId(userId, opp.id())) {
                continue;
            }

            int matchScore = opp.matchScore() != null ? opp.matchScore() : 80;
            String reason = opp.requiredSkills() != null && !opp.requiredSkills().isEmpty()
                    ? "Target requirements match: " + String.join(", ", opp.requiredSkills())
                    : "Matches your career goals and current skill profile.";

            String priority = matchScore >= 85 ? "HIGH" : "MEDIUM";

            list.add(new RecommendationDtos.RecommendationView(
                    opp.id(),
                    "OPPORTUNITY",
                    "OPPORTUNITY",
                    opp.id(),
                    opp.title() + " at " + opp.companyName(),
                    opp.type() + " • " + (opp.location() != null ? opp.location() : "Remote"),
                    matchScore,
                    reason,
                    priority,
                    "NEW",
                    "/opportunity-details.html?id=" + opp.id(),
                    "View & Apply",
                    Map.of("companyName", opp.companyName(), "deadline", opp.applicationDeadline() != null ? opp.applicationDeadline().toString() : "")
            ));

            if (list.size() >= boundedLimit) break;
        }

        list.sort((a, b) -> Integer.compare(b.score(), a.score()));
        return list;
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationView> getSkillRecommendations(Long userId) {
        RecommendationDtos.StudentProfileContext context = studentContextService.buildContext(userId);
        List<RecommendationDtos.SkillGapView> gaps = skillGapEngine.analyzeGaps(context.skills(), context.targetRole());

        List<RecommendationDtos.RecommendationView> list = new ArrayList<>();
        long tempId = 1000;
        for (RecommendationDtos.SkillGapView gap : gaps) {
            int score = "CRITICAL".equalsIgnoreCase(gap.priority()) ? 95 :
                    "HIGH".equalsIgnoreCase(gap.priority()) ? 85 : 75;

            list.add(new RecommendationDtos.RecommendationView(
                    tempId++,
                    "SKILL",
                    "SKILL",
                    null,
                    "Master " + gap.skillName(),
                    "Target Level: " + gap.targetLevel() + " • " + gap.priority() + " Priority",
                    score,
                    gap.suggestedAction(),
                    gap.priority(),
                    "NEW",
                    "/coding.html",
                    "Practice Skill",
                    Map.of("skillName", gap.skillName(), "targetLevel", gap.targetLevel())
            ));
            if (list.size() >= 5) break;
        }
        return list;
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationView> getNewsRecommendations(Long userId, int limit) {
        List<RecommendedNewsDTO> newsList = newsRecommendationService.recommend(userId, limit);
        return newsList.stream().map(n -> new RecommendationDtos.RecommendationView(
                n.article().id(),
                "NEWS",
                "NEWS_ARTICLE",
                n.article().id(),
                n.article().title(),
                n.article().sourceName() + " • " + n.article().category(),
                n.relevanceScore(),
                n.reason(),
                n.relevanceScore() >= 85 ? "HIGH" : "MEDIUM",
                "NEW",
                "/news-details.html?id=" + n.article().id(),
                "Read Article",
                Map.of("category", n.article().category(), "source", n.article().sourceName())
        )).toList();
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationView> getCommunityRecommendations(Long userId, int limit) {
        List<CommunityRecommendationDTO> comms = communityRecommendationService.recommend(userId, limit);
        return comms.stream().map(c -> new RecommendationDtos.RecommendationView(
                c.community().id(),
                "COMMUNITY",
                "COMMUNITY",
                c.community().id(),
                c.community().name(),
                c.community().category() + " • " + c.community().memberCount() + " members",
                c.relevanceScore(),
                c.reason(),
                "MEDIUM",
                "NEW",
                "/community-details.html?id=" + c.community().id(),
                "Join Community",
                Map.of("memberCount", c.community().memberCount(), "category", c.community().category())
        )).toList();
    }

    @Transactional(readOnly = true)
    public RecommendationDtos.DailyPlanView getDailyRecommendations(Long userId) {
        RecommendationDtos.StudentProfileContext context = studentContextService.buildContext(userId);
        List<RecommendationDtos.RecommendationView> priorities = new ArrayList<>();

        List<RecommendationDtos.RecommendationView> opps = getOpportunityRecommendations(userId, 1);
        if (!opps.isEmpty()) {
            priorities.add(opps.get(0));
        }

        List<RecommendationDtos.RecommendationView> skills = getSkillRecommendations(userId);
        if (!skills.isEmpty()) {
            priorities.add(skills.get(0));
        }

        if (context.completedInterviewsCount() == 0 || context.completedInterviewsCount() < 3) {
            priorities.add(new RecommendationDtos.RecommendationView(
                    9991L,
                    "INTERVIEW",
                    "INTERVIEW",
                    null,
                    "Complete a Mock Technical Interview",
                    "Target Role: " + context.targetRole(),
                    90,
                    "Improve interview readiness and evaluate technical articulation.",
                    "HIGH",
                    "NEW",
                    "/interview.html",
                    "Start Mock Interview",
                    Collections.emptyMap()
            ));
        }

        if (context.latestAtsScore() == null || context.latestAtsScore() < 75) {
            priorities.add(new RecommendationDtos.RecommendationView(
                    9992L,
                    "RESUME",
                    "RESUME",
                    null,
                    "Optimize Resume ATS Keyword Alignment",
                    "Current ATS: " + (context.latestAtsScore() != null ? context.latestAtsScore() + "/100" : "Unanalyzed"),
                    88,
                    "Higher ATS match rates increase shortlist probabilities by 3x.",
                    "HIGH",
                    "NEW",
                    "/resume.html",
                    "Analyze Resume",
                    Collections.emptyMap()
            ));
        }

        List<RecommendationDtos.RecommendationView> news = getNewsRecommendations(userId, 1);
        if (!news.isEmpty()) {
            priorities.add(news.get(0));
        }

        return new RecommendationDtos.DailyPlanView(
                LocalDate.now(),
                "Here are your top high-impact actions for today aligned with your " + context.targetRole() + " goals.",
                priorities
        );
    }

    @Transactional(readOnly = true)
    public RecommendationDtos.WeeklyPlanView getWeeklyRecommendations(Long userId) {
        RecommendationDtos.StudentProfileContext context = studentContextService.buildContext(userId);
        List<RecommendationDtos.SkillGapView> gaps = skillGapEngine.analyzeGaps(context.skills(), context.targetRole());
        List<RecommendationDtos.RecommendationView> daily = getDailyRecommendations(userId).priorities();

        return new RecommendationDtos.WeeklyPlanView(
                LocalDate.now(),
                context.targetRole(),
                3,
                5,
                daily,
                gaps
        );
    }

    @Transactional
    public void dismissRecommendation(Long userId, Long recommendationId) {
        recommendationRepository.findById(recommendationId).ifPresent(rec -> {
            if (rec.getUser().getId().equals(userId)) {
                rec.setStatus(Recommendation.Status.DISMISSED);
                recommendationRepository.save(rec);
            }
        });
    }

    @Transactional
    public void recordFeedback(Long userId, Long recommendationId, String feedbackStr, String comment) {
        Recommendation rec = recommendationRepository.findById(recommendationId)
                .orElse(null);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (rec != null && !rec.getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Unauthorized recommendation access");
        }

        RecommendationFeedback.FeedbackType type = "NOT_HELPFUL".equalsIgnoreCase(feedbackStr)
                ? RecommendationFeedback.FeedbackType.NOT_HELPFUL : RecommendationFeedback.FeedbackType.HELPFUL;

        RecommendationFeedback feedback = feedbackRepository.findByRecommendationIdAndUserId(recommendationId, userId)
                .orElse(new RecommendationFeedback());

        if (rec != null) feedback.setRecommendation(rec);
        feedback.setUser(user);
        feedback.setFeedback(type);
        feedback.setComment(comment != null ? comment.trim() : null);
        feedbackRepository.save(feedback);
    }
}

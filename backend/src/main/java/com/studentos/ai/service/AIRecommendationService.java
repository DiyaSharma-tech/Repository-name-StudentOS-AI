package com.studentos.ai.service;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.ai.context.StudentContextService;
import com.studentos.ai.dto.AIRecommendationDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, rule-based recommendations shown to the student so the
 * dashboard and mentor page always have useful next steps - even when the
 * AI provider is offline. Rules read only the student's real context.
 */
@Service
public class AIRecommendationService {

    private static final int MAX_RECOMMENDATIONS = 5;

    private final StudentContextService contextService;

    public AIRecommendationService(StudentContextService contextService) {
        this.contextService = contextService;
    }

    @Transactional(readOnly = true)
    public List<AIRecommendationDTO> getRecommendations(Long userId) {
        StudentAIContext c = contextService.build(userId);
        List<AIRecommendationDTO> recommendations = new ArrayList<>();

        if (!c.roadmap().hasRoadmap()) {
            recommendations.add(new AIRecommendationDTO(
                    "ROADMAP",
                    "Create your learning roadmap",
                    "An AI-generated roadmap turns your career goal into step-by-step milestones.",
                    "/roadmap.html", 10));
        } else if (c.roadmap().overallProgress() < 100 && c.roadmap().nextMilestoneTitle() != null) {
            recommendations.add(new AIRecommendationDTO(
                    "ROADMAP",
                    "Continue: " + c.roadmap().nextMilestoneTitle(),
                    "Your next milestone is ready. Complete it to keep your progress moving.",
                    "/roadmap.html", 8));
        }

        if (!c.coding().topicProgress().isEmpty()) {
            com.studentos.ai.context.StudentAIContext.TopicInfo weakest = c.coding().topicProgress().get(0);
            recommendations.add(new AIRecommendationDTO(
                    "CODING",
                    "Practice " + weakest.topic(),
                    "It's your weakest coding topic (" + weakest.solvedCount() + " solved). A few problems here pay off fast.",
                    "/coding.html", 7));
        } else if (c.coding().solved() < 5) {
            recommendations.add(new AIRecommendationDTO(
                    "CODING",
                    "Start practicing coding",
                    "Solve your first problems to build interview skills and earn XP.",
                    "/coding.html", 6));
        }

        if (!c.resume().hasResume()) {
            recommendations.add(new AIRecommendationDTO(
                    "RESUME",
                    "Create your resume",
                    "Build an ATS-friendly resume to get shortlisted for interviews.",
                    "/resume.html", 9));
        } else if (c.resume().score() != null && c.resume().score() < 70) {
            recommendations.add(new AIRecommendationDTO(
                    "RESUME",
                    "Improve your resume score",
                    "Your resume scores " + c.resume().score() + "/100. Fix the gaps to boost your ATS match.",
                    "/resume.html", 6));
        }

        if (c.placement().available() && c.placement().overall() < 70) {
            recommendations.add(new AIRecommendationDTO(
                    "PLACEMENT",
                    "Raise your placement readiness",
                    "Your overall readiness is " + c.placement().overall() + "%. Check what's dragging it down.",
                    "/dashboard.html", 9));
        }

        if (c.classroom().overallProgress() < 50) {
            recommendations.add(new AIRecommendationDTO(
                    "STUDY",
                    "Complete your classroom topics",
                    "You've covered " + c.classroom().overallProgress() + "% of your syllabus. Keep the momentum.",
                    "/classroom.html", 5));
        }

        return recommendations.size() > MAX_RECOMMENDATIONS
                ? recommendations.subList(0, MAX_RECOMMENDATIONS)
                : recommendations;
    }
}

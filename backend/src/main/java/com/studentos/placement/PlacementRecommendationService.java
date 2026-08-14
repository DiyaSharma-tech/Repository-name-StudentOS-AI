package com.studentos.placement;

import com.studentos.placement.dto.PlacementReadinessDTO;
import com.studentos.placement.dto.PlacementRecommendationDTO;
import com.studentos.profile.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deterministic placement recommendation (US-PLACE-13, sections 35-40).
 *
 * The weakest readiness component decides the focus; actions are a fixed
 * enum the frontend maps to its own routes. No AI is involved - this is
 * a rule on persisted module data, so the dashboard and the AI Mentor
 * always see the same numbers.
 */
@Service
public class PlacementRecommendationService {

    private final PlacementReadinessService readinessService;
    private final ProfileRepository profileRepository;

    public PlacementRecommendationService(PlacementReadinessService readinessService,
                                          ProfileRepository profileRepository) {
        this.readinessService = readinessService;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public PlacementRecommendationDTO recommend(Long userId) {
        if (profileRepository.findByUserId(userId).isEmpty()) {
            return new PlacementRecommendationDTO(
                    "PROFILE",
                    "Build your placement profile",
                    "Complete your academic and skill profile first so we can compute "
                            + "your placement readiness.",
                    java.util.List.of(
                            PlacementRecommendationDTO.Action.IMPROVE_RESUME,
                            PlacementRecommendationDTO.Action.PRACTICE_CODING,
                            PlacementRecommendationDTO.Action.START_INTERVIEW,
                            PlacementRecommendationDTO.Action.VIEW_COMPANIES));
        }
        PlacementReadinessDTO readiness = readinessService.computeAndPersist(userId);
        if (!readiness.available()) {
            return new PlacementRecommendationDTO(
                    "PROFILE",
                    "Build your placement profile",
                    "Complete your resume, solve coding problems, and take a mock interview "
                            + "so we can compute your readiness.",
                    java.util.List.of(
                            PlacementRecommendationDTO.Action.IMPROVE_RESUME,
                            PlacementRecommendationDTO.Action.PRACTICE_CODING,
                            PlacementRecommendationDTO.Action.START_INTERVIEW,
                            PlacementRecommendationDTO.Action.VIEW_COMPANIES));
        }
        return recommendationFor(readiness);
    }

    private PlacementRecommendationDTO recommendationFor(PlacementReadinessDTO r) {
        // Lowest component first; ties resolved by the fixed order below.
        int[] scores = {r.resumeScore(), r.codingScore(), r.interviewScore(),
                r.skillsScore(), r.roadmapScore()};
        String[] names = {"Resume", "Coding", "Interview", "Skills", "Roadmap"};
        int weakest = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] < scores[weakest]) {
                weakest = i;
            }
        }
        String score = "Score: " + scores[weakest] + "/100";
        return switch (weakest) {
            case 0 -> new PlacementRecommendationDTO("RESUME", "Improve your resume",
                    "Your resume is the weakest placement component. " + score + " - tighten "
                            + "projects, keywords, and ATS formatting.",
                    java.util.List.of(PlacementRecommendationDTO.Action.IMPROVE_RESUME,
                            PlacementRecommendationDTO.Action.ASK_AI_MENTOR));
            case 1 -> new PlacementRecommendationDTO("CODING", "Practice coding problems",
                    "Coding readiness is your weakest placement component. " + score + " - "
                            + "solve problems across easy/medium/hard bands.",
                    java.util.List.of(PlacementRecommendationDTO.Action.PRACTICE_CODING,
                            PlacementRecommendationDTO.Action.OPEN_ROADMAP));
            case 2 -> new PlacementRecommendationDTO("INTERVIEW", "Take mock interviews",
                    "Interview readiness is your weakest placement component. " + score + " - "
                            + "run a mock interview and review the feedback.",
                    java.util.List.of(PlacementRecommendationDTO.Action.START_INTERVIEW,
                            PlacementRecommendationDTO.Action.ASK_AI_MENTOR));
            case 3 -> new PlacementRecommendationDTO("SKILLS", "Expand your technical skills",
                    "Skill coverage is your weakest placement component. " + score + " - "
                            + "target the skills companies list in their requirements.",
                    java.util.List.of(PlacementRecommendationDTO.Action.OPEN_ROADMAP,
                            PlacementRecommendationDTO.Action.VIEW_COMPANIES));
            default -> new PlacementRecommendationDTO("ROADMAP", "Follow your learning roadmap",
                    "Roadmap progress is your weakest placement component. " + score + " - "
                            + "complete the pending milestones.",
                    java.util.List.of(PlacementRecommendationDTO.Action.OPEN_ROADMAP,
                            PlacementRecommendationDTO.Action.PRACTICE_CODING));
        };
    }
}

package com.studentos.interview.service;

import com.studentos.interview.dto.InterviewRecommendationDTO;
import com.studentos.interview.entity.InterviewScore;
import com.studentos.interview.repository.InterviewScoreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Deterministic recommendations derived from the student's stored scores and
 * question history. No AI calls here; results are stable, cheap, and safe
 * (actions are a fixed enum the frontend maps to its own routes).
 */
@Service
public class InterviewRecommendationService {

    private final InterviewScoreRepository scoreRepository;

    public InterviewRecommendationService(InterviewScoreRepository scoreRepository) {
        this.scoreRepository = scoreRepository;
    }

    @Transactional(readOnly = true)
    public InterviewRecommendationDTO getRecommendations(Long userId) {
        List<InterviewScore> scores = scoreRepository.findByUserIdOrderByCompletedAtDesc(userId);
        if (scores.isEmpty()) {
            return new InterviewRecommendationDTO(
                    "interview",
                    "Start your first mock interview",
                    "No attempt data yet. A mock interview will build your baseline scores and unlock personalized recommendations.",
                    List.of(InterviewRecommendationDTO.Action.START_INTERVIEW));
        }

        Map<String, Double> dims = Map.of(
                "Technical", avgDim(scores, InterviewScore::getTechnicalScore),
                "Communication", avgDim(scores, InterviewScore::getCommunicationScore),
                "Behavioral", avgDim(scores, InterviewScore::getBehavioralScore),
                "Coding", avgDim(scores, InterviewScore::getCodingScore));
        String weakest = dims.entrySet().stream()
                .min(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Technical");

        int latest = scores.get(0).getOverallScore();
        String title;
        String description;
        List<InterviewRecommendationDTO.Action> actions = new ArrayList<>();
        if (latest >= 85) {
            title = "You are interview-ready";
            description = "Your latest score (" + latest + ") is in the strong band. Push into harder topics to keep improving.";
            actions.add(InterviewRecommendationDTO.Action.PRACTICE_DSA);
        } else if (latest >= 70) {
            title = "Focus on " + weakest.toLowerCase() + " skills";
            description = "Your latest score (" + latest + ") is solid. Strengthening " + weakest.toLowerCase() + " should push you into the strong band.";
            actions.add(InterviewRecommendationDTO.Action.START_INTERVIEW);
            actions.add(InterviewRecommendationDTO.Action.ASK_AI_MENTOR);
        } else {
            title = "Rebuild your fundamentals";
            description = "Your latest score (" + latest + ") is below target. Book two short interviews this week and review the feedback topics below.";
            actions.add(InterviewRecommendationDTO.Action.OPEN_ROADMAP);
            actions.add(InterviewRecommendationDTO.Action.START_INTERVIEW);
        }

        List<String> weakTopics = List.of(
                weakest.equals("Coding") ? "coding fundamentals" : weakest.toLowerCase() + " skills",
                scores.get(0).getTopic() == null ? "a new interview type" : scores.get(0).getTopic().toLowerCase());

        return new InterviewRecommendationDTO("interview", title, description, actions);
    }

    private double avgDim(List<InterviewScore> scores, java.util.function.Function<InterviewScore, Integer> extractor) {
        double sum = 0;
        int n = 0;
        for (InterviewScore s : scores) {
            Integer v = extractor.apply(s);
            if (v != null) {
                sum += v;
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }
}

package com.studentos.dashboard;

import com.studentos.dashboard.dto.PlacementReadinessDTO;
import com.studentos.dashboard.dto.RecommendationDTO;
import com.studentos.dashboard.dto.ResumeSummaryDTO;
import com.studentos.dashboard.dto.RoadmapProgressDTO;
import com.studentos.dashboard.dto.SubjectProgressDTO;
import com.studentos.profile.StudentProfile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Rule-based recommendations built from the student's real dashboard data.
 * Rules are applied in priority order and the list is capped at 5.
 */
@Service("dashboardRecommendationService")
public class RecommendationService {

    private static final int MAX_RECOMMENDATIONS = 5;

    public List<RecommendationDTO> build(StudentProfile profile,
                                         RoadmapProgressDTO roadmap,
                                         List<SubjectProgressDTO> subjects,
                                         long problemsSolved,
                                         ResumeSummaryDTO resume,
                                         PlacementReadinessDTO placement) {
        List<RecommendationDTO> out = new ArrayList<>();

        if (profile == null) {
            out.add(new RecommendationDTO(
                    "Complete your AI identity",
                    "Fill in your profile so your dashboard and recommendations become truly personalized.",
                    "PROFILE"));
        }

        if (!roadmap.hasRoadmap()) {
            out.add(new RecommendationDTO(
                    "Create your learning roadmap",
                    "Pick a goal and we will build a step-by-step roadmap tailored to you.",
                    "ROADMAP"));
        } else if (roadmap.currentMilestone() != null) {
            out.add(new RecommendationDTO(
                    "Complete \"" + roadmap.currentMilestone().title() + "\" next",
                    "You are already on " + roadmap.roadmapName() + ". Finish the milestone in progress to keep moving.",
                    "ROADMAP"));
        }

        subjects.stream()
                .min(Comparator.comparingInt(SubjectProgressDTO::progress))
                .filter(s -> s.progress() < 50)
                .ifPresent(s -> out.add(new RecommendationDTO(
                        "Focus on " + s.name(),
                        "You are at " + s.progress() + "% in " + s.name() + ". Revise it before your next assessment.",
                        "LEARNING")));

        if (problemsSolved == 0) {
            out.add(new RecommendationDTO(
                    "Solve your first coding problem",
                    "Earn your first XP with an easy problem and start building your streak.",
                    "CODING"));
        } else if (problemsSolved < 20) {
            out.add(new RecommendationDTO(
                    "Solve 2 medium problems",
                    "You have solved " + problemsSolved + " problems. Medium problems give 30 XP each.",
                    "CODING"));
        }

        if (!resume.available()) {
            out.add(new RecommendationDTO(
                    "Upload your resume for analysis",
                    "Get an AI score plus ATS tips to pass recruiter filters.",
                    "RESUME"));
        } else if (resume.atsScore() != null && resume.atsScore() < 70) {
            out.add(new RecommendationDTO(
                    "Improve your resume keywords",
                    "Your ATS score is " + resume.atsScore() + ". Add missing role keywords to reach 80+.",
                    "RESUME"));
        }

        if (placement.available()) {
            String weakest = weakestDimension(placement);
            if (weakest != null) {
                out.add(new RecommendationDTO(
                        "Book a mock interview",
                        "Your " + weakest + " needs practice. A mock interview will raise your readiness score.",
                        "PLACEMENT"));
            }
        }

        return out.size() <= MAX_RECOMMENDATIONS ? out : out.subList(0, MAX_RECOMMENDATIONS);
    }

    private String weakestDimension(PlacementReadinessDTO p) {
        int min = Math.min(Math.min(p.dsa(), p.coreCs()),
                Math.min(Math.min(p.resumeScore(), p.interview()), p.communication()));
        if (min >= 60) {
            return null;
        }
        if (p.dsa() == min) return "DSA";
        if (p.coreCs() == min) return "core CS fundamentals";
        if (p.resumeScore() == min) return "resume quality";
        if (p.interview() == min) return "interview skills";
        return "communication";
    }
}

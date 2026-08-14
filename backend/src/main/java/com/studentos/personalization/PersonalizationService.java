package com.studentos.personalization;

import com.studentos.ai.context.StudentAIContext;
import com.studentos.opportunity.OpportunityRecommendationService;
import com.studentos.opportunity.dto.RecommendationDTO;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class PersonalizationService {

    private final com.studentos.ai.context.StudentContextService contextService;
    private final OpportunityApplicationRepository applicationRepository;
    private final OpportunityRecommendationService opportunityRecommendationService;

    public PersonalizationService(
            @Qualifier("mentorStudentContextService") com.studentos.ai.context.StudentContextService contextService,
            OpportunityApplicationRepository applicationRepository,
            OpportunityRecommendationService opportunityRecommendationService) {
        this.contextService = contextService;
        this.applicationRepository = applicationRepository;
        this.opportunityRecommendationService = opportunityRecommendationService;
    }

    @Transactional(readOnly = true)
    public PersonalizationDtos.PersonalizationResponse build(Long userId) {
        StudentAIContext context = contextService.build(userId);
        List<OpportunityApplication> applications = applicationRepository.findByUserIdOrderByAppliedAtDesc(userId);

        List<PersonalizationDtos.InsightView> weakAreas = weakAreas(context, applications);
        List<PersonalizationDtos.InsightView> strongAreas = strongAreas(context);

        List<PersonalizationDtos.ActionView> learning = learningActions(context);
        List<PersonalizationDtos.ActionView> coding = codingActions(context);
        List<PersonalizationDtos.ActionView> resume = resumeActions(context);
        List<PersonalizationDtos.ActionView> interview = interviewActions(context, applications);
        List<PersonalizationDtos.ActionView> placement = placementActions(context, applications);
        List<PersonalizationDtos.ActionView> opportunities = opportunityActions(userId);

        List<PersonalizationDtos.ActionView> candidates = new ArrayList<>();
        if (isProfileIncomplete(context)) {
            candidates.add(action("ONBOARDING", "Complete AI Identity",
                    "Add your branch, semester, skills and career goal.",
                    "StudentOS needs your profile before it can make high-confidence recommendations.",
                    "HIGH",
                    "/profile.html"));
        }
        candidates.addAll(resume);
        candidates.addAll(interview);
        candidates.addAll(coding);
        candidates.addAll(learning);
        candidates.addAll(placement);
        candidates.addAll(opportunities);

        PersonalizationDtos.ActionView next = candidates.stream()
                .min(Comparator.comparingInt(this::priorityRank))
                .orElse(new PersonalizationDtos.ActionView(
                        "ONBOARDING",
                        "Complete AI Identity",
                        "Add your career goal, skills and interests to unlock personalized guidance.",
                        "StudentOS needs your profile before it can make high-confidence recommendations.",
                        "HIGH",
                        "/profile.html"));

        PersonalizationDtos.FocusView focus = currentFocus(next, weakAreas, context);
        PersonalizationDtos.MentorContextView mentorContext = mentorContext(context, weakAreas, strongAreas, focus, next);

        return new PersonalizationDtos.PersonalizationResponse(
                focus,
                next,
                limit(weakAreas, 6),
                limit(strongAreas, 6),
                limit(learning, 3),
                limit(coding, 3),
                limit(opportunities, 3),
                limit(resume, 3),
                limit(interview, 3),
                limit(placement, 3),
                mentorContext);
    }

    private List<PersonalizationDtos.InsightView> weakAreas(StudentAIContext c, List<OpportunityApplication> applications) {
        List<PersonalizationDtos.InsightView> list = new ArrayList<>();
        if (isProfileIncomplete(c)) {
            list.add(weak("AI Identity", "Your profile is missing core personalization fields.", "HIGH",
                    "Complete your AI Identity profile.", null));
        }
        if (!c.resume().hasResume()) {
            list.add(weak("Resume", "No resume has been uploaded or built yet.", "HIGH",
                    "Upload or build a resume to unlock ATS and placement insights.", null));
        } else if (scoreBelow(c.resume().atsScore(), 70)) {
            list.add(weak("Resume", "ATS score is below the placement-ready threshold.", "HIGH",
                    "Improve missing keywords and project descriptions.", c.resume().atsScore()));
        }
        if (c.classroom().totalTopics() > 0 && c.classroom().overallProgress() < 50) {
            list.add(weak("Core Learning", "Classroom completion is below 50%.", "MEDIUM",
                    "Continue the lowest-progress classroom subject.", c.classroom().overallProgress()));
        }
        if (c.coding().solved() < 5) {
            list.add(weak("DSA", "Coding practice has fewer than 5 solved problems.", "HIGH",
                    "Solve 2 Easy array or string problems.", (int) c.coding().solved()));
        } else if (c.coding().attempted() > c.coding().solved() * 2) {
            list.add(weak("Coding Accuracy", "Many coding attempts are not ending in accepted solutions.", "MEDIUM",
                    "Review recent wrong answers before moving to harder problems.", null));
        }
        c.coding().topicProgress().stream()
                .filter(t -> t.solvedCount() == 0)
                .limit(2)
                .forEach(t -> list.add(weak(t.topic(), "No solved problems recorded for this coding topic.", "MEDIUM",
                        "Practice one beginner problem in " + t.topic() + ".", 0)));
        if (c.roadmap().hasRoadmap() && c.roadmap().overallProgress() < 40) {
            list.add(weak("Roadmap", "Roadmap progress is still early.", "MEDIUM",
                    c.roadmap().nextMilestoneTitle() != null
                            ? "Complete " + c.roadmap().nextMilestoneTitle() + "."
                            : "Complete the next available roadmap milestone.",
                    c.roadmap().overallProgress()));
        }
        if (!c.interview().hasAttempts()) {
            list.add(weak("Interview", "No mock interview attempts are recorded.", "MEDIUM",
                    "Complete one mock interview to establish interview readiness.", null));
        } else if (scoreBelow(c.interview().averageScore(), 65)) {
            list.add(weak("Interview", "Average mock interview score is below 65%.", "HIGH",
                    "Practice the weakest interview mode and review feedback.", c.interview().averageScore()));
        }
        if (c.placement().available() && scoreBelow(c.placement().overall(), 60)) {
            list.add(weak("Placement", "Placement readiness is below 60%.", "HIGH",
                    "Prioritize resume, coding and interview readiness actions.", c.placement().overall()));
        }
        if (applications.stream().anyMatch(a -> a.getStatus() == OpportunityApplication.Status.INTERVIEW)) {
            list.add(weak("Application Interview", "At least one application is in interview stage.", "HIGH",
                    "Run a mock interview before the next application round.", null));
        }
        return list;
    }

    private List<PersonalizationDtos.InsightView> strongAreas(StudentAIContext c) {
        List<PersonalizationDtos.InsightView> list = new ArrayList<>();
        c.classroom().subjects().stream()
                .filter(s -> s.progress() >= 75)
                .forEach(s -> list.add(strong(s.name(), "Strong classroom completion.", "LOW",
                        "Use this strength in projects and interview answers.", s.progress())));
        if (c.coding().solved() >= 20) {
            list.add(strong("Coding", "You have solved at least 20 coding problems.", "LOW",
                    "Move toward Medium difficulty and timed practice.", (int) c.coding().solved()));
        }
        if (scoreAtLeast(c.resume().atsScore(), 80)) {
            list.add(strong("Resume", "ATS score is strong.", "LOW",
                    "Start applying to high-match opportunities.", c.resume().atsScore()));
        }
        if (scoreAtLeast(c.interview().averageScore(), 80)) {
            list.add(strong("Interview", "Mock interview average is strong.", "LOW",
                    "Maintain readiness with targeted practice.", c.interview().averageScore()));
        }
        if (c.placement().available() && scoreAtLeast(c.placement().overall(), 75)) {
            list.add(strong("Placement", "Placement readiness is above 75%.", "LOW",
                    "Focus on matched applications and company-specific prep.", c.placement().overall()));
        }
        return list;
    }

    private List<PersonalizationDtos.ActionView> learningActions(StudentAIContext c) {
        List<PersonalizationDtos.ActionView> actions = new ArrayList<>();
        c.classroom().subjects().stream()
                .min(Comparator.comparingInt(StudentAIContext.SubjectInfo::progress))
                .ifPresent(subject -> {
                    if (subject.total() == 0) {
                        actions.add(action("LEARNING", "Start " + subject.name(),
                                "Complete the first topic to initialize your learning progress.",
                                "This subject has no completed topics yet.", "MEDIUM", "/classroom.html"));
                    } else if (subject.progress() < 70) {
                        actions.add(action("LEARNING", "Continue " + subject.name(),
                                "Complete the next topic in this subject.",
                                subject.name() + " is your lowest-progress classroom area.", "MEDIUM", "/classroom.html"));
                    }
                });
        if (c.classroom().totalTopics() == 0) {
            actions.add(action("LEARNING", "Open Classroom",
                    "Start DBMS or Java learning to create a learning baseline.",
                    "No classroom progress exists yet.", "MEDIUM", "/classroom.html"));
        }
        return actions;
    }

    private List<PersonalizationDtos.ActionView> codingActions(StudentAIContext c) {
        List<PersonalizationDtos.ActionView> actions = new ArrayList<>();
        if (c.coding().solved() == 0) {
            actions.add(action("CODING", "Solve your first coding problem",
                    "Start with an Easy arrays or strings problem.",
                    "Coding recommendations need solved-problem history.", "HIGH", "/coding.html"));
            return actions;
        }
        if (c.coding().solved() < 10) {
            actions.add(action("CODING", "Build DSA consistency",
                    "Solve 2 Easy array or string problems.",
                    "You are still building your early coding base.", "HIGH", "/coding.html"));
        } else {
            actions.add(action("CODING", "Increase difficulty",
                    "Attempt one Medium problem in your weakest topic.",
                    "Your solved count is ready for harder practice.", "MEDIUM", "/coding.html"));
        }
        c.coding().topicProgress().stream()
                .min(Comparator.comparingInt(StudentAIContext.TopicInfo::solvedCount))
                .ifPresent(t -> actions.add(action("CODING", "Practice " + t.topic(),
                        "Solve one targeted problem in " + t.topic() + ".",
                        "This is your lowest recorded coding topic.", "MEDIUM", "/coding.html")));
        return actions;
    }

    private List<PersonalizationDtos.ActionView> resumeActions(StudentAIContext c) {
        List<PersonalizationDtos.ActionView> actions = new ArrayList<>();
        if (!c.resume().hasResume()) {
            actions.add(action("RESUME", "Upload or build your resume",
                    "Create a resume so StudentOS can compute ATS and placement readiness.",
                    "No resume is available for analysis.", "HIGH", "/resume.html"));
            return actions;
        }
        if (c.resume().atsScore() == null) {
            actions.add(action("RESUME", "Analyze your resume",
                    "Run ATS analysis to identify missing keywords and improvement areas.",
                    "A resume exists but has no latest ATS analysis.", "HIGH", "/resume.html"));
        } else if (c.resume().atsScore() < 75) {
            String missing = c.resume().missingSkills().isEmpty()
                    ? "missing keywords"
                    : String.join(", ", limit(c.resume().missingSkills(), 3));
            actions.add(action("RESUME", "Improve resume ATS",
                    "Add stronger evidence for " + missing + ".",
                    "ATS score is below 75%.", "HIGH", "/resume.html"));
        }
        return actions;
    }

    private List<PersonalizationDtos.ActionView> interviewActions(StudentAIContext c, List<OpportunityApplication> applications) {
        List<PersonalizationDtos.ActionView> actions = new ArrayList<>();
        boolean interviewStage = applications.stream().anyMatch(a -> a.getStatus() == OpportunityApplication.Status.INTERVIEW);
        if (interviewStage) {
            actions.add(action("INTERVIEW", "Prepare for application interview",
                    "Complete one mock interview aligned to your target role.",
                    "One of your applications is currently in INTERVIEW status.", "HIGH", "/interview.html"));
        } else if (!c.interview().hasAttempts()) {
            actions.add(action("INTERVIEW", "Complete a baseline mock interview",
                    "Start with a technical or HR mock interview.",
                    "No interview readiness score exists yet.", "MEDIUM", "/interview.html"));
        } else if (c.interview().averageScore() != null && c.interview().averageScore() < 70) {
            actions.add(action("INTERVIEW", "Review mock interview feedback",
                    "Practice the weak areas from your latest mock interview.",
                    "Average interview score is below 70%.", "HIGH", "/interview.html"));
        }
        return actions;
    }

    private List<PersonalizationDtos.ActionView> placementActions(StudentAIContext c, List<OpportunityApplication> applications) {
        List<PersonalizationDtos.ActionView> actions = new ArrayList<>();
        if (!c.placement().available()) {
            actions.add(action("PLACEMENT", "Initialize placement readiness",
                    "Complete profile, resume and coding practice to calculate readiness.",
                    "Placement readiness needs more student signals.", "LOW", "/placement.html"));
            return actions;
        }
        if (c.placement().dsa() != null && c.placement().dsa() < 60) {
            actions.add(action("PLACEMENT", "Improve DSA readiness",
                    "Use coding practice to raise placement DSA readiness.",
                    "DSA is the lowest placement readiness dimension.", "HIGH", "/coding.html"));
        }
        if (c.placement().resumeScore() != null && c.placement().resumeScore() < 70) {
            actions.add(action("PLACEMENT", "Improve resume readiness",
                    "Update resume keywords and quantified project outcomes.",
                    "Resume readiness is below placement threshold.", "HIGH", "/resume.html"));
        }
        if (applications.isEmpty()) {
            actions.add(action("PLACEMENT", "Apply to one matched opportunity",
                    "Use opportunity matching to start application tracking.",
                    "No opportunity applications are recorded yet.", "MEDIUM", "/opportunities.html"));
        }
        return actions;
    }

    private List<PersonalizationDtos.ActionView> opportunityActions(Long userId) {
        try {
            return opportunityRecommendationService.recommend(userId, 3).stream()
                    .map(this::toOpportunityAction)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (RuntimeException ignored) {
            return List.of();
        }
    }

    private PersonalizationDtos.ActionView toOpportunityAction(RecommendationDTO recommendation) {
        if (recommendation == null || recommendation.opportunity() == null) return null;
        String why = recommendation.reasons() == null || recommendation.reasons().isEmpty()
                ? "This opportunity matches your profile signals."
                : String.join(" ", limit(recommendation.reasons(), 2));
        return action("OPPORTUNITY",
                "Review " + recommendation.opportunity().title(),
                "Check match details and apply if it fits your goals.",
                why,
                recommendation.opportunity().matchScore() != null && recommendation.opportunity().matchScore() >= 80 ? "MEDIUM" : "LOW",
                "/opportunity-details.html?id=" + recommendation.opportunity().id());
    }

    private PersonalizationDtos.FocusView currentFocus(
            PersonalizationDtos.ActionView next,
            List<PersonalizationDtos.InsightView> weakAreas,
            StudentAIContext context) {
        String area = next.type();
        String title = switch (area) {
            case "RESUME" -> "Improve Resume";
            case "CODING" -> "Improve DSA readiness";
            case "LEARNING" -> "Complete Core Learning";
            case "INTERVIEW" -> "Interview Preparation";
            case "PLACEMENT" -> "Placement Readiness";
            case "OPPORTUNITY" -> "Apply to Matched Opportunities";
            default -> "Complete AI Identity";
        };
        String why = weakAreas.stream()
                .filter(w -> normalize(area).contains(normalize(w.area())) || normalize(w.area()).contains(normalize(area)))
                .findFirst()
                .map(PersonalizationDtos.InsightView::reason)
                .orElse(next.why());
        if ("CODING".equals(area) && context.classroom().overallProgress() >= 70 && context.coding().solved() < 10) {
            why = "Your classroom progress is stronger than your coding practice, so DSA is the best next lever.";
        }
        return new PersonalizationDtos.FocusView(area, title, why, next.priority(), next.route());
    }

    private PersonalizationDtos.MentorContextView mentorContext(
            StudentAIContext c,
            List<PersonalizationDtos.InsightView> weakAreas,
            List<PersonalizationDtos.InsightView> strongAreas,
            PersonalizationDtos.FocusView focus,
            PersonalizationDtos.ActionView next) {
        return new PersonalizationDtos.MentorContextView(
                c.profile().careerGoal(),
                c.profile().dreamCompany(),
                limit(c.profile().skills(), 10),
                weakAreas.stream().map(PersonalizationDtos.InsightView::area).limit(6).toList(),
                strongAreas.stream().map(PersonalizationDtos.InsightView::area).limit(6).toList(),
                focus.title(),
                next.title(),
                c.resume().score(),
                c.resume().atsScore(),
                c.coding().solved(),
                c.roadmap().hasRoadmap() ? c.roadmap().overallProgress() : null,
                c.placement().available() ? c.placement().overall() : null);
    }

    private boolean isProfileIncomplete(StudentAIContext c) {
        return isBlank(c.profile().careerGoal())
                || c.profile().skills() == null
                || c.profile().skills().isEmpty()
                || isBlank(c.profile().branch())
                || c.profile().semester() == null;
    }

    private PersonalizationDtos.InsightView weak(String area, String reason, String severity,
                                                 String action, Integer score) {
        return new PersonalizationDtos.InsightView(area, reason, severity, action, score);
    }

    private PersonalizationDtos.InsightView strong(String area, String reason, String severity,
                                                   String action, Integer score) {
        return new PersonalizationDtos.InsightView(area, reason, severity, action, score);
    }

    private PersonalizationDtos.ActionView action(String type, String title, String description,
                                                  String why, String priority, String route) {
        return new PersonalizationDtos.ActionView(type, title, description, why, priority, route);
    }

    private int priorityRank(PersonalizationDtos.ActionView action) {
        return switch (action.priority()) {
            case "HIGH" -> 0;
            case "MEDIUM" -> 1;
            default -> 2;
        };
    }

    private static boolean scoreBelow(Integer score, int threshold) {
        return score != null && score < threshold;
    }

    private static boolean scoreAtLeast(Integer score, int threshold) {
        return score != null && score >= threshold;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static <T> List<T> limit(List<T> values, int size) {
        if (values == null || values.isEmpty()) return List.of();
        return values.size() <= size ? values : values.subList(0, size);
    }
}

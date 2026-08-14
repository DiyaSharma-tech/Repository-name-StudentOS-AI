package com.studentos.competition;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
class CompetitionSeedService {
    private final CompetitionEventRepository events;
    private final CompetitionProblemStatementRepository problems;

    CompetitionSeedService(CompetitionEventRepository events, CompetitionProblemStatementRepository problems) {
        this.events = events;
        this.problems = problems;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void seedDemoCompetitions() {
        if (events.countByDataSource(CompetitionEvent.DataSource.DEMO) > 0) return;
        CompetitionEvent hackathon = new CompetitionEvent();
        hackathon.setTitle("StudentOS AI Build Sprint");
        hackathon.setOrganizer("StudentOS Demo Events");
        hackathon.setDescription("Demo hackathon data for validating the competition command center workflow.");
        hackathon.setEventType(CompetitionEvent.EventType.HACKATHON);
        hackathon.setDataSource(CompetitionEvent.DataSource.DEMO);
        hackathon.setMode(CompetitionEvent.Mode.ONLINE);
        hackathon.setLocation("Online");
        hackathon.setRegistrationDeadline(LocalDate.now().plusDays(7));
        hackathon.setTeamFormationDeadline(LocalDate.now().plusDays(9));
        hackathon.setProblemSelectionDeadline(LocalDate.now().plusDays(10));
        hackathon.setSubmissionDeadline(LocalDate.now().plusDays(14));
        hackathon.setDemoDate(LocalDate.now().plusDays(15));
        hackathon.setResultDate(LocalDate.now().plusDays(20));
        hackathon.setEligibility("Open to students with a StudentOS account.");
        hackathon.setMinTeamSize(1);
        hackathon.setMaxTeamSize(4);
        hackathon.setSkills(List.of("Java", "Spring Boot", "JavaScript", "AI", "Testing", "Presentation"));
        hackathon.setTechnologies(List.of("Spring Boot", "H2", "Vanilla JS", "AI Provider"));
        hackathon.setSubmissionRequirements(List.of("README", "Demo URL", "GitHub Repository", "Presentation"));
        hackathon.setRules("Use original work and document any AI-generated assistance.");
        hackathon.setTechnologyRequirements("Any web stack is acceptable if the demo is reproducible.");
        hackathon.setPrizeInfo("Demo prize data only.");
        hackathon.setOfficialUrl("https://example.com/studentos-ai-build-sprint");
        hackathon = events.save(hackathon);
        addProblem(hackathon.getId(), "AI Study Workflow", "Build a focused workflow that helps a student plan, track, and review learning work.", List.of("Authenticated workspace", "Task tracking", "Demo evidence"));
        addProblem(hackathon.getId(), "Career Evidence Builder", "Help students convert project work into resume and portfolio evidence.", List.of("Project workspace", "README draft", "Portfolio conversion"));

        CompetitionEvent contest = new CompetitionEvent();
        contest.setTitle("Campus Coding Challenge");
        contest.setOrganizer("StudentOS Demo Events");
        contest.setDescription("Demo coding contest data for deadline and saved-event validation.");
        contest.setEventType(CompetitionEvent.EventType.CODING_CONTEST);
        contest.setDataSource(CompetitionEvent.DataSource.DEMO);
        contest.setMode(CompetitionEvent.Mode.HYBRID);
        contest.setLocation("Campus Lab + Online");
        contest.setRegistrationDeadline(LocalDate.now().plusDays(3));
        contest.setSubmissionDeadline(LocalDate.now().plusDays(5));
        contest.setMinTeamSize(1);
        contest.setMaxTeamSize(2);
        contest.setSkills(List.of("DSA", "Java", "Python"));
        contest.setSubmissionRequirements(List.of("Source Code"));
        events.save(contest);
    }

    private void addProblem(Long competitionId, String title, String description, List<String> requirements) {
        CompetitionProblemStatement problem = new CompetitionProblemStatement();
        problem.setCompetitionId(competitionId);
        problem.setTitle(title);
        problem.setDescription(description);
        problem.setCategory("Student Productivity");
        problem.setDifficulty("INTERMEDIATE");
        problem.setRequirements(requirements);
        problem.setSubmissionRequirements(List.of("README", "Demo URL"));
        problems.save(problem);
    }
}

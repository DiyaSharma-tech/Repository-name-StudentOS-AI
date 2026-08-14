package com.studentos.competition;

import com.studentos.portfolio.PortfolioDtos;
import com.studentos.portfolio.ProjectTask;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class CompetitionDtos {
    private CompetitionDtos() {}

    public record EventRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 180) String organizer,
            @Size(max = 8000) String description,
            CompetitionEvent.EventType eventType,
            LocalDate startDate,
            LocalDate registrationDeadline,
            LocalDate teamFormationDeadline,
            LocalDate problemSelectionDeadline,
            LocalDate submissionDeadline,
            LocalDate demoDate,
            LocalDate resultDate,
            @Size(max = 180) String location,
            CompetitionEvent.Mode mode,
            @Size(max = 4000) String eligibility,
            Integer minTeamSize,
            Integer maxTeamSize,
            List<String> skills,
            List<String> technologies,
            @Size(max = 4000) String prizeInfo,
            @Size(max = 500) String officialUrl,
            @Size(max = 6000) String rules,
            @Size(max = 4000) String teamRequirements,
            @Size(max = 4000) String technologyRequirements,
            List<String> submissionRequirements,
            List<String> resources,
            boolean allowLateSubmission,
            CompetitionEvent.Status status,
            CompetitionEvent.DataSource dataSource) {}

    public record ProblemRequest(@NotBlank @Size(max = 200) String title,
                                 @Size(max = 8000) String description,
                                 @Size(max = 120) String category,
                                 @Size(max = 60) String difficulty,
                                 List<String> requirements,
                                 @Size(max = 4000) String constraintsText,
                                 List<String> submissionRequirements) {}

    public record EventCard(Long id, String title, String organizer, CompetitionEvent.EventType eventType,
                            CompetitionEvent.DataSource dataSource, LocalDate startDate,
                            LocalDate registrationDeadline, LocalDate submissionDeadline, String location,
                            CompetitionEvent.Mode mode, String eligibility, Integer minTeamSize,
                            Integer maxTeamSize, List<String> skills, CompetitionEvent.Status status,
                            String deadlineState, Long daysToSubmission, boolean saved,
                            CompetitionParticipation.LifecycleStatus participationStatus) {}

    public record EventDetail(EventCard event, String description, String rules, String teamRequirements,
                              String technologyRequirements, String prizeInfo, String officialUrl,
                              List<String> submissionRequirements, List<String> resources,
                              Map<String, LocalDate> timeline, List<ProblemView> problems,
                              TeamView team, Long projectId, ReadinessView readiness,
                              SubmissionView submission) {}

    public record ProblemView(Long id, String title, String description, String category, String difficulty,
                              List<String> requirements, String constraintsText,
                              List<String> submissionRequirements, boolean selected) {}

    public record TeamRequest(@NotBlank @Size(max = 120) String name) {}

    public record InviteRequest(Long studentUserId, CompetitionTeamMember.Role role) {}

    public record TeamView(Long id, String name, Long ownerId, List<MemberView> members,
                           int activeMemberCount, Integer minTeamSize, Integer maxTeamSize,
                           List<String> recommendations, Map<String, String> coverage) {}

    public record MemberView(Long id, Long userId, CompetitionTeamMember.Role role,
                             CompetitionTeamMember.Status status, LocalDateTime joinedAt) {}

    public record InvitationView(Long id, Long teamId, Long inviterUserId, Long inviteeUserId,
                                 CompetitionTeamInvitation.Status status, LocalDateTime createdAt) {}

    public record WorkspaceCreateRequest(@Size(max = 140) String projectTitle) {}

    public record ReadinessView(int score, String state, List<ChecklistItem> checklist, List<String> explanation) {}

    public record ChecklistItem(String key, String label, boolean complete, String source) {}

    public record SubmissionRequest(boolean confirmed, @Size(max = 500) String submissionUrl,
                                    @Size(max = 500) String repositoryUrl,
                                    @Size(max = 500) String demoUrl,
                                    @Size(max = 500) String presentationUrl,
                                    @Size(max = 500) String videoUrl,
                                    @Size(max = 4000) String notes) {}

    public record SubmissionView(LocalDateTime submittedAt, String submissionUrl, String repositoryUrl,
                                 String demoUrl, String presentationUrl, String videoUrl, String notes) {}

    public record AiRequest(String mode, String question, Integer durationMinutes, String answer) {}

    public record AiResponse(String mode, String answer, boolean aiUsed) {}

    public record IdeaView(String title, String concept, List<String> coreFeatures,
                           List<String> technologySuggestions, List<String> advantages,
                           List<String> risks, String difficulty,
                           Map<String, Integer> transparentScores) {}

    public record IdeasResponse(boolean aiUsed, List<IdeaView> ideas) {}

    public record AcceptMvpRequest(List<PortfolioDtos.TaskRequest> tasks) {}

    public static PortfolioDtos.TaskRequest task(String title, String description, ProjectTask.Priority priority) {
        return new PortfolioDtos.TaskRequest(title, description, ProjectTask.Status.TODO, priority, 60, null, null, null);
    }
}

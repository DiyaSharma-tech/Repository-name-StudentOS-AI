package com.studentos.competition;

import com.studentos.common.JsonListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "competition_events", indexes = {
        @Index(name = "idx_competitions_type", columnList = "event_type"),
        @Index(name = "idx_competitions_status", columnList = "status"),
        @Index(name = "idx_competitions_registration_deadline", columnList = "registration_deadline"),
        @Index(name = "idx_competitions_submission_deadline", columnList = "submission_deadline")
})
public class CompetitionEvent {
    public enum EventType { HACKATHON, CODING_CONTEST, PROJECT_COMPETITION, IDEATHON, TECH_EVENT, CASE_COMPETITION, COLLEGE_COMPETITION, OTHER }
    public enum Status { ACTIVE, CLOSED, DRAFT, ARCHIVED }
    public enum DataSource { LIVE, DATABASE, DEMO }
    public enum Mode { ONLINE, OFFLINE, HYBRID, UNKNOWN }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(length = 180)
    private String organizer;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private EventType eventType = EventType.HACKATHON;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status = Status.ACTIVE;
    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 20)
    private DataSource dataSource = DataSource.DATABASE;
    @Column(name = "start_date")
    private LocalDate startDate;
    @Column(name = "registration_deadline")
    private LocalDate registrationDeadline;
    @Column(name = "team_formation_deadline")
    private LocalDate teamFormationDeadline;
    @Column(name = "problem_selection_deadline")
    private LocalDate problemSelectionDeadline;
    @Column(name = "submission_deadline")
    private LocalDate submissionDeadline;
    @Column(name = "demo_date")
    private LocalDate demoDate;
    @Column(name = "result_date")
    private LocalDate resultDate;
    @Column(length = 180)
    private String location;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Mode mode = Mode.UNKNOWN;
    @Column(columnDefinition = "TEXT")
    private String eligibility;
    @Column(name = "min_team_size")
    private Integer minTeamSize;
    @Column(name = "max_team_size")
    private Integer maxTeamSize;
    @Convert(converter = JsonListConverter.class)
    @Column(columnDefinition = "json")
    private List<String> skills = new ArrayList<>();
    @Convert(converter = JsonListConverter.class)
    @Column(columnDefinition = "json")
    private List<String> technologies = new ArrayList<>();
    @Column(name = "prize_info", columnDefinition = "TEXT")
    private String prizeInfo;
    @Column(name = "official_url", length = 500)
    private String officialUrl;
    @Column(columnDefinition = "TEXT")
    private String rules;
    @Column(name = "team_requirements", columnDefinition = "TEXT")
    private String teamRequirements;
    @Column(name = "technology_requirements", columnDefinition = "TEXT")
    private String technologyRequirements;
    @Convert(converter = JsonListConverter.class)
    @Column(name = "submission_requirements", columnDefinition = "json")
    private List<String> submissionRequirements = new ArrayList<>();
    @Convert(converter = JsonListConverter.class)
    @Column(columnDefinition = "json")
    private List<String> resources = new ArrayList<>();
    @Column(name = "allow_late_submission", nullable = false)
    private boolean allowLateSubmission;
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getOrganizer() { return organizer; }
    public void setOrganizer(String organizer) { this.organizer = organizer; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public EventType getEventType() { return eventType; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public DataSource getDataSource() { return dataSource; }
    public void setDataSource(DataSource dataSource) { this.dataSource = dataSource; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getRegistrationDeadline() { return registrationDeadline; }
    public void setRegistrationDeadline(LocalDate registrationDeadline) { this.registrationDeadline = registrationDeadline; }
    public LocalDate getTeamFormationDeadline() { return teamFormationDeadline; }
    public void setTeamFormationDeadline(LocalDate teamFormationDeadline) { this.teamFormationDeadline = teamFormationDeadline; }
    public LocalDate getProblemSelectionDeadline() { return problemSelectionDeadline; }
    public void setProblemSelectionDeadline(LocalDate problemSelectionDeadline) { this.problemSelectionDeadline = problemSelectionDeadline; }
    public LocalDate getSubmissionDeadline() { return submissionDeadline; }
    public void setSubmissionDeadline(LocalDate submissionDeadline) { this.submissionDeadline = submissionDeadline; }
    public LocalDate getDemoDate() { return demoDate; }
    public void setDemoDate(LocalDate demoDate) { this.demoDate = demoDate; }
    public LocalDate getResultDate() { return resultDate; }
    public void setResultDate(LocalDate resultDate) { this.resultDate = resultDate; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Mode getMode() { return mode; }
    public void setMode(Mode mode) { this.mode = mode; }
    public String getEligibility() { return eligibility; }
    public void setEligibility(String eligibility) { this.eligibility = eligibility; }
    public Integer getMinTeamSize() { return minTeamSize; }
    public void setMinTeamSize(Integer minTeamSize) { this.minTeamSize = minTeamSize; }
    public Integer getMaxTeamSize() { return maxTeamSize; }
    public void setMaxTeamSize(Integer maxTeamSize) { this.maxTeamSize = maxTeamSize; }
    public List<String> getSkills() { return skills; }
    public void setSkills(List<String> skills) { this.skills = skills; }
    public List<String> getTechnologies() { return technologies; }
    public void setTechnologies(List<String> technologies) { this.technologies = technologies; }
    public String getPrizeInfo() { return prizeInfo; }
    public void setPrizeInfo(String prizeInfo) { this.prizeInfo = prizeInfo; }
    public String getOfficialUrl() { return officialUrl; }
    public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
    public String getRules() { return rules; }
    public void setRules(String rules) { this.rules = rules; }
    public String getTeamRequirements() { return teamRequirements; }
    public void setTeamRequirements(String teamRequirements) { this.teamRequirements = teamRequirements; }
    public String getTechnologyRequirements() { return technologyRequirements; }
    public void setTechnologyRequirements(String technologyRequirements) { this.technologyRequirements = technologyRequirements; }
    public List<String> getSubmissionRequirements() { return submissionRequirements; }
    public void setSubmissionRequirements(List<String> submissionRequirements) { this.submissionRequirements = submissionRequirements; }
    public List<String> getResources() { return resources; }
    public void setResources(List<String> resources) { this.resources = resources; }
    public boolean isAllowLateSubmission() { return allowLateSubmission; }
    public void setAllowLateSubmission(boolean allowLateSubmission) { this.allowLateSubmission = allowLateSubmission; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}

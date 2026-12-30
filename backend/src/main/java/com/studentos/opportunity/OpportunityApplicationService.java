package com.studentos.opportunity;

import com.studentos.admin.AuditLogService;
import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.opportunity.dto.OpportunityAdminApplicationDTO;
import com.studentos.opportunity.dto.OpportunityAnalyticsDTO;
import com.studentos.opportunity.dto.OpportunityApplicationDTO;
import com.studentos.opportunity.dto.ApplicationPreparationDTO;
import com.studentos.opportunity.dto.OpportunityMatchDTO;
import com.studentos.opportunity.entity.Opportunity;
import com.studentos.opportunity.entity.OpportunityActivity;
import com.studentos.opportunity.entity.OpportunityApplication;
import com.studentos.opportunity.entity.OpportunityApplicationHistory;
import com.studentos.opportunity.repository.OpportunityApplicationHistoryRepository;
import com.studentos.opportunity.repository.OpportunityApplicationRepository;
import com.studentos.opportunity.repository.OpportunityRepository;
import com.studentos.placement.PlacementNotificationService;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.resume.Resume;
import com.studentos.resume.ResumeRepository;
import com.studentos.security.UserPrincipal;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Opportunity application tracking & administration (US-OPP-12/30/31/32).
 */
@Service
public class OpportunityApplicationService {

    private final OpportunityRepository opportunityRepository;
    private final OpportunityApplicationRepository applicationRepository;
    private final OpportunityApplicationHistoryRepository historyRepository;
    private final OpportunityEligibilityService eligibilityService;
    private final OpportunityMatchService matchService;
    private final OpportunityActivityService activityService;
    private final PlacementNotificationService notificationService;
    private final OpportunityUrlValidator urlValidator;
    private final OpportunityRateLimiter rateLimiter;
    private final CompanyRepository companyRepository;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public OpportunityApplicationService(OpportunityRepository opportunityRepository,
                                         OpportunityApplicationRepository applicationRepository,
                                         OpportunityApplicationHistoryRepository historyRepository,
                                         OpportunityEligibilityService eligibilityService,
                                         OpportunityMatchService matchService,
                                         OpportunityActivityService activityService,
                                         PlacementNotificationService notificationService,
                                         OpportunityUrlValidator urlValidator,
                                         OpportunityRateLimiter rateLimiter,
                                         CompanyRepository companyRepository,
                                         ResumeRepository resumeRepository,
                                         UserRepository userRepository,
                                         AuditLogService auditLogService) {
        this.opportunityRepository = opportunityRepository;
        this.applicationRepository = applicationRepository;
        this.historyRepository = historyRepository;
        this.eligibilityService = eligibilityService;
        this.matchService = matchService;
        this.activityService = activityService;
        this.notificationService = notificationService;
        this.urlValidator = urlValidator;
        this.rateLimiter = rateLimiter;
        this.companyRepository = companyRepository;
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    /**
     * Start an application with optional resume selection and cover letter.
     */
    @Transactional
    public ApplyResult apply(Long userId, Long opportunityId, ApplyRequest request) {
        rateLimiter.check(userId, "apply");
        Opportunity opportunity = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        Opportunity.Status status = opportunity.effectiveStatus(LocalDateTime.now());
        if (status == Opportunity.Status.CLOSED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Applications are closed.");
        }
        if (status == Opportunity.Status.EXPIRED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The application deadline has passed.");
        }
        if (status == Opportunity.Status.DRAFT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This opportunity is not open yet.");
        }

        String eligibility = eligibilityService.check(userId, opportunity).status();
        if ("NOT_ELIGIBLE".equals(eligibility)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "You are not eligible for this opportunity.");
        }

        if (applicationRepository.existsByUserIdAndOpportunityId(userId, opportunityId)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "You have already applied to this opportunity.");
        }

        Long resumeId = null;
        String coverLetter = null;
        if (request != null) {
            if (request.resumeId() != null) {
                Resume resume = resumeRepository.findById(request.resumeId())
                        .orElseThrow(() -> new ResourceNotFoundException("Selected resume not found"));
                if (!resume.getUserId().equals(userId)) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "You may only submit your own resume.");
                }
                resumeId = resume.getId();
            }
            if (request.coverLetter() != null && !request.coverLetter().isBlank()) {
                coverLetter = clean(request.coverLetter(), 5000, null);
            }
        }

        String externalUrl = null;
        OpportunityApplication application = new OpportunityApplication();
        application.setUserId(userId);
        application.setOpportunityId(opportunityId);
        application.setResumeId(resumeId);
        application.setCoverLetter(coverLetter);

        if (opportunity.getApplicationUrl() != null && !opportunity.getApplicationUrl().isBlank()) {
            externalUrl = urlValidator.requireSafe(opportunity.getApplicationUrl());
            application.setStatus(OpportunityApplication.Status.INTERESTED);
        } else {
            application.setStatus(OpportunityApplication.Status.APPLIED);
        }

        try {
            application = applicationRepository.save(application);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "You have already applied to this opportunity.");
        }

        String initialNote = "UNKNOWN".equals(eligibility)
                ? "Application created; eligibility has incomplete profile data and needs review."
                : "Application created";
        history(application, "NONE", application.getStatus().name(), initialNote);
        activityService.record(userId, opportunityId, OpportunityActivity.ActivityType.APPLIED);

        if (application.getStatus() == OpportunityApplication.Status.APPLIED) {
            notificationService.notify(userId, "OPP_APPLIED", "Application submitted",
                    "Your application for " + opportunity.getTitle() + " has been recorded.",
                    opportunityId);
        }
        return new ApplyResult(application.getId(), application.getStatus().name(), externalUrl);
    }

    public ApplyResult apply(Long userId, Long opportunityId) {
        return apply(userId, opportunityId, null);
    }

    /** Confirmation after returning from external application. */
    @Transactional
    public OpportunityApplicationDTO confirm(Long userId, Long applicationId, boolean applied) {
        OpportunityApplication application = owned(userId, applicationId);
        if (applied && application.getStatus() == OpportunityApplication.Status.INTERESTED) {
            application.setStatus(OpportunityApplication.Status.APPLIED);
            applicationRepository.save(application);
            history(application, "INTERESTED", "APPLIED", "Confirmed by student after external application");
            activityService.record(userId, application.getOpportunityId(),
                    OpportunityActivity.ActivityType.APPLIED);
            Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId())
                    .orElse(null);
            if (opportunity != null) {
                notificationService.notify(userId, "OPP_APPLIED", "Application submitted",
                        "Your application for " + opportunity.getTitle() + " has been recorded.",
                        opportunity.getId());
            }
        }
        return toDto(userId, application);
    }

    /** Withdraw application */
    @Transactional
    public OpportunityApplicationDTO withdraw(Long userId, Long applicationId) {
        OpportunityApplication application = owned(userId, applicationId);
        if (application.getStatus() == OpportunityApplication.Status.INTERESTED
                || application.getStatus() == OpportunityApplication.Status.APPLIED) {
            application.setStatus(OpportunityApplication.Status.WITHDRAWN);
            application.setWithdrawnAt(LocalDateTime.now());
            applicationRepository.save(application);
            history(application, "APPLIED", "WITHDRAWN", "Withdrawn by student");
        } else {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This application can no longer be withdrawn in its current state ("
                            + application.getStatus() + ").");
        }
        return toDto(userId, application);
    }

    @Transactional
    public OpportunityApplicationDTO addEvent(Long userId, Long applicationId, EventRequest request) {
        OpportunityApplication application = owned(userId, applicationId);
        OpportunityApplication.Status oldStatus = application.getStatus();
        OpportunityApplication.Status newStatus = parseStatus(request == null ? null : request.status());
        if (oldStatus == newStatus) {
            if (request != null && request.notes() != null && !request.notes().isBlank()) {
                appendNote(application, request.notes());
                applicationRepository.save(application);
                history(application, oldStatus.name(), newStatus.name(), clean(request.notes(), 2000, null));
            }
            return toDto(userId, application);
        }
        if (!isValidTransition(oldStatus, newStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + oldStatus + " to " + newStatus);
        }
        application.setStatus(newStatus);
        if (newStatus == OpportunityApplication.Status.SHORTLISTED
                || newStatus == OpportunityApplication.Status.INTERVIEW
                || newStatus == OpportunityApplication.Status.OFFERED
                || newStatus == OpportunityApplication.Status.SELECTED) {
            application.setReviewedAt(LocalDateTime.now());
        }
        if (newStatus == OpportunityApplication.Status.WITHDRAWN) {
            application.setWithdrawnAt(LocalDateTime.now());
        }
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            appendNote(application, request.notes());
        }
        applicationRepository.save(application);
        history(application, oldStatus.name(), newStatus.name(), request == null ? null : request.notes());
        notifyStudentTransition(application, newStatus);
        return toDto(userId, application);
    }

    @Transactional
    public OpportunityApplicationDTO patch(Long userId, Long applicationId, PatchRequest request) {
        OpportunityApplication application = owned(userId, applicationId);
        if (request != null && request.notes() != null) {
            application.setNotes(clean(request.notes(), 4000, ""));
        }
        if (request != null && request.status() != null && !request.status().isBlank()) {
            return addEvent(userId, applicationId, new EventRequest(request.status(), request.notes()));
        }
        applicationRepository.save(application);
        history(application, application.getStatus().name(), application.getStatus().name(), "Notes updated");
        return toDto(userId, application);
    }

    @Transactional(readOnly = true)
    public ApplicationPreparationDTO prepare(Long userId, Long applicationId) {
        OpportunityApplication application = owned(userId, applicationId);
        Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId())
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        OpportunityMatchDTO match = matchService.match(userId, opportunity);
        String companyName = opportunity.getCompanyId() == null ? null
                : companyRepository.findById(opportunity.getCompanyId())
                        .map(com.studentos.placement.entity.Company::getName).orElse(null);
        String decision = advisorDecision(match, opportunity);
        List<ApplicationPreparationDTO.ChecklistItem> checklist = new ArrayList<>();
        checklist.add(item("RESUME", application.getResumeId() != null ? "READY" : "NEEDS_REVIEW",
                application.getResumeId() != null ? "Resume #" + application.getResumeId() + " selected"
                        : "Select or review a resume before applying"));
        checklist.add(item("REQUIREMENTS", "REVIEWED",
                match.totalRequiredSkills() + " required skill(s) checked"));
        checklist.add(item("SKILLS", match.missingSkills().isEmpty() ? "READY" : "GAP",
                match.missingSkills().isEmpty() ? "Required skills are covered"
                        : "Potential skill gaps: " + String.join(", ", match.missingSkills())));
        checklist.add(item("PROJECTS", match.relevantProjects().isEmpty() ? "NEEDS_REVIEW" : "READY",
                match.relevantProjects().isEmpty() ? "Add project evidence if available"
                        : String.join(", ", match.relevantProjects())));
        checklist.add(item("INTERVIEW", application.getStatus() == OpportunityApplication.Status.INTERVIEW
                        || application.getStatus() == OpportunityApplication.Status.SHORTLISTED ? "READY" : "AVAILABLE",
                "Mock interview preparation is available from the interview command center"));
        return new ApplicationPreparationDTO(application.getId(), opportunity.getId(), opportunity.getTitle(),
                companyName, opportunity.getRole(), decision, advisorExplanation(decision, match, opportunity),
                match.overallMatch(), match.matchLevel(), match.eligibilityStatus(), checklist,
                match.missingSkills(), match.relevantProjects(), match.resumeMissingKeywords(),
                List.of(
                        new ApplicationPreparationDTO.ActionLink("Improve resume", "/resume.html", "RESUME"),
                        new ApplicationPreparationDTO.ActionLink("Practice coding", "/coding.html", "CODING"),
                        new ApplicationPreparationDTO.ActionLink("Mock interview", "/placement.html#interview-command", "INTERVIEW"),
                        new ApplicationPreparationDTO.ActionLink("Career Copilot", "/career-copilot.html", "CAREER")
                ));
    }

    /** Admin status transition update */
    @Transactional
    public OpportunityApplicationDTO updateStatusByAdmin(UserPrincipal actor, Long applicationId, String newStatusStr, String notes) {
        OpportunityApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        OpportunityApplication.Status newStatus = parseStatus(newStatusStr);
        OpportunityApplication.Status oldStatus = application.getStatus();

        if (oldStatus == newStatus) {
            return toDto(application.getUserId(), application);
        }

        if (!isValidTransition(oldStatus, newStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + oldStatus + " to " + newStatus);
        }

        application.setStatus(newStatus);
        if (newStatus == OpportunityApplication.Status.SHORTLISTED
                || newStatus == OpportunityApplication.Status.INTERVIEW
                || newStatus == OpportunityApplication.Status.OFFERED) {
            application.setReviewedAt(LocalDateTime.now());
        }
        if (notes != null && !notes.isBlank()) {
            application.setNotes(clean(notes, 2000, application.getNotes()));
        }
        applicationRepository.save(application);

        history(application, oldStatus.name(), newStatus.name(), notes);

        Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId()).orElse(null);
        String oppTitle = opportunity == null ? "the opportunity" : opportunity.getTitle();

        notificationService.notify(application.getUserId(), "OPP_STATUS_" + newStatus.name(),
                "Application Status Updated",
                "Your application for " + oppTitle + " is now " + newStatus.name().replace('_', ' ') + ".",
                application.getOpportunityId());

        auditLogService.record(actor, "APPLICATION_STATUS_UPDATED", "APPLICATION", applicationId,
                "Changed status from " + oldStatus + " to " + newStatus + (notes != null ? ": " + notes : ""));

        return toDto(application.getUserId(), application);
    }

    @Transactional(readOnly = true)
    public List<OpportunityApplicationDTO> listFor(Long userId) {
        return toDtos(userId, applicationRepository.findByUserIdOrderByAppliedAtDesc(userId));
    }

    @Transactional(readOnly = true)
    public Page<OpportunityApplicationDTO> listFor(Long userId, String status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by("appliedAt").descending());
        Page<OpportunityApplication> applications = (status != null && !status.isBlank())
                ? applicationRepository.findByUserIdAndStatus(userId, parseStatus(status), pageable)
                : applicationRepository.findByUserId(userId, pageable);
        return new PageImpl<>(toDtos(userId, applications.getContent()), pageable,
                applications.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OpportunityApplicationDTO detailFor(Long userId, Long applicationId) {
        return toDto(userId, owned(userId, applicationId));
    }

    @Transactional(readOnly = true)
    public OpportunityApplicationDTO detailForAdmin(Long applicationId) {
        OpportunityApplication app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return toDto(app.getUserId(), app);
    }

    @Transactional(readOnly = true)
    public List<OpportunityApplicationDTO.HistoryEntry> historyFor(Long userId, Long applicationId, UserPrincipal actor) {
        OpportunityApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (!application.getUserId().equals(userId) && !isStaff(actor)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied to application history");
        }
        return historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
                .map(h -> new OpportunityApplicationDTO.HistoryEntry(h.getFromStatus(),
                        h.getToStatus(), h.getChangedAt(), h.getNotes()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<OpportunityAdminApplicationDTO> listOpportunityApplicationsForAdmin(Long opportunityId, String status, int page, int size) {
        Opportunity opp = opportunityRepository.findById(opportunityId)
                .orElseThrow(() -> new ResourceNotFoundException("Opportunity not found"));
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by("appliedAt").descending());

        Page<OpportunityApplication> appPage = (status != null && !status.isBlank())
                ? applicationRepository.findByOpportunityIdAndStatus(opportunityId, parseStatus(status), pageable)
                : applicationRepository.findByOpportunityId(opportunityId, pageable);

        List<OpportunityApplication> applications = appPage.getContent();
        Map<Long, User> users = userRepository.findAllById(
                        applications.stream().map(OpportunityApplication::getUserId).distinct().toList())
                .stream().collect(java.util.stream.Collectors.toMap(User::getId, user -> user));

        List<OpportunityAdminApplicationDTO> list = applications.stream().map(app -> {
            User u = users.get(app.getUserId());
            String name = u == null ? "Unknown Student" : u.getName();
            String email = u == null ? "" : u.getEmail();
            Integer matchScore = matchService.match(app.getUserId(), opp).overallMatch();
            return new OpportunityAdminApplicationDTO(
                    app.getId(),
                    opp.getId(),
                    opp.getTitle(),
                    app.getUserId(),
                    name,
                    email,
                    app.getResumeId(),
                    app.getCoverLetter(),
                    app.getStatus(),
                    app.getAppliedAt(),
                    app.getLastUpdatedAt(),
                    app.getReviewedAt(),
                    app.getNotes(),
                    matchScore
            );
        }).toList();

        return new PageImpl<>(list, pageable, appPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OpportunityAnalyticsDTO getAnalytics() {
        long total = opportunityRepository.count();
        long published = opportunityRepository.countByStatus(Opportunity.Status.ACTIVE);
        long closed = opportunityRepository.countByStatus(Opportunity.Status.CLOSED);
        long expired = opportunityRepository.countByStatus(Opportunity.Status.EXPIRED);
        long draft = opportunityRepository.countByStatus(Opportunity.Status.DRAFT);
        long totalApps = applicationRepository.count();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OpportunityApplication.Status s : OpportunityApplication.Status.values()) {
            byStatus.put(s.name(), applicationRepository.countByStatus(s));
        }

        double conversion = totalApps > 0
                ? (double) byStatus.getOrDefault("OFFERED", 0L) / totalApps * 100.0
                : 0.0;

        return new OpportunityAnalyticsDTO(total, published, closed, expired, draft, totalApps, byStatus, conversion);
    }

    private boolean isValidTransition(OpportunityApplication.Status from, OpportunityApplication.Status to) {
        if (from == to) return true;
        return switch (from) {
            case INTERESTED -> to == OpportunityApplication.Status.APPLIED || to == OpportunityApplication.Status.WITHDRAWN;
            case APPLIED -> to == OpportunityApplication.Status.ASSESSMENT || to == OpportunityApplication.Status.SHORTLISTED || to == OpportunityApplication.Status.INTERVIEW
                    || to == OpportunityApplication.Status.OFFERED || to == OpportunityApplication.Status.SELECTED || to == OpportunityApplication.Status.REJECTED
                    || to == OpportunityApplication.Status.WITHDRAWN;
            case ASSESSMENT -> to == OpportunityApplication.Status.SHORTLISTED || to == OpportunityApplication.Status.INTERVIEW
                    || to == OpportunityApplication.Status.REJECTED || to == OpportunityApplication.Status.WITHDRAWN;
            case SHORTLISTED -> to == OpportunityApplication.Status.INTERVIEW || to == OpportunityApplication.Status.OFFERED
                    || to == OpportunityApplication.Status.SELECTED || to == OpportunityApplication.Status.REJECTED || to == OpportunityApplication.Status.WITHDRAWN;
            case INTERVIEW -> to == OpportunityApplication.Status.OFFERED || to == OpportunityApplication.Status.SELECTED || to == OpportunityApplication.Status.REJECTED
                    || to == OpportunityApplication.Status.WITHDRAWN;
            case OFFERED -> to == OpportunityApplication.Status.SELECTED || to == OpportunityApplication.Status.REJECTED || to == OpportunityApplication.Status.WITHDRAWN;
            case SELECTED, REJECTED, WITHDRAWN -> false;
        };
    }

    private OpportunityApplication.Status parseStatus(String value) {
        if (value == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Status cannot be null");
        String norm = value.trim().toUpperCase(Locale.ROOT);
        if ("OFFER".equals(norm)) return OpportunityApplication.Status.OFFERED;
        if ("UNDER_REVIEW".equals(norm)) return OpportunityApplication.Status.APPLIED;
        if ("PENDING".equals(norm)) return OpportunityApplication.Status.APPLIED;
        try {
            return OpportunityApplication.Status.valueOf(norm);
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid application status: " + value);
        }
    }

    private OpportunityApplication owned(Long userId, Long applicationId) {
        return applicationRepository.findByUserIdAndId(userId, applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private void history(OpportunityApplication application, String from, String to, String notes) {
        historyRepository.save(new OpportunityApplicationHistory(
                application.getId(), from, to, clean(notes, 2000, null)));
    }

    private void notifyStudentTransition(OpportunityApplication application, OpportunityApplication.Status status) {
        Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId()).orElse(null);
        String title = opportunity == null ? "your application" : opportunity.getTitle();
        notificationService.notify(application.getUserId(), "OPP_STATUS_" + status.name(),
                "Application update", title + " is now " + status.name().replace('_', ' ') + ".",
                application.getOpportunityId());
    }

    private void appendNote(OpportunityApplication application, String note) {
        String cleanNote = clean(note, 1000, "");
        String current = application.getNotes();
        application.setNotes(clean((current == null || current.isBlank()) ? cleanNote
                : current + "\n" + cleanNote, 4000, current));
    }

    private List<OpportunityApplicationDTO> toDtos(Long userId, List<OpportunityApplication> applications) {
        if (applications.isEmpty()) return List.of();

        List<Long> opportunityIds = applications.stream()
                .map(OpportunityApplication::getOpportunityId).distinct().toList();
        Map<Long, Opportunity> opportunities = opportunityRepository.findAllById(opportunityIds).stream()
                .collect(java.util.stream.Collectors.toMap(Opportunity::getId, opportunity -> opportunity));
        List<Long> companyIds = opportunities.values().stream()
                .map(Opportunity::getCompanyId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, String> companyNames = companyRepository.findAllById(companyIds).stream()
                .collect(java.util.stream.Collectors.toMap(
                        com.studentos.placement.entity.Company::getId,
                        com.studentos.placement.entity.Company::getName));
        List<Long> applicationIds = applications.stream().map(OpportunityApplication::getId).toList();
        Map<Long, List<OpportunityApplicationHistory>> histories = historyRepository
                .findByApplicationIdInOrderByChangedAtAsc(applicationIds).stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        OpportunityApplicationHistory::getApplicationId));
        List<Opportunity> availableOpportunities = applications.stream()
                .map(application -> opportunities.get(application.getOpportunityId()))
                .filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, com.studentos.opportunity.dto.OpportunityMatchDTO> matches =
                matchService.matchAll(userId, availableOpportunities);

        return applications.stream().map(application -> {
            Opportunity opportunity = opportunities.get(application.getOpportunityId());
            String companyName = opportunity == null ? null : companyNames.get(opportunity.getCompanyId());
            com.studentos.opportunity.dto.OpportunityMatchDTO match = opportunity == null
                    ? null : matches.get(opportunity.getId());
            Integer matchScore = match == null ? null : match.overallMatch();
            List<OpportunityApplicationDTO.HistoryEntry> history = histories
                    .getOrDefault(application.getId(), List.of()).stream()
                    .map(h -> new OpportunityApplicationDTO.HistoryEntry(
                            h.getFromStatus(), h.getToStatus(), h.getChangedAt(), h.getNotes()))
                    .toList();
            Long days = opportunity == null || opportunity.getApplicationDeadline() == null ? null
                    : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(),
                            opportunity.getApplicationDeadline().toLocalDate());
            return new OpportunityApplicationDTO(application.getId(),
                    application.getOpportunityId(),
                    opportunity == null ? "Unknown opportunity" : opportunity.getTitle(),
                    companyName, application.getStatus(), application.getAppliedAt(),
                    application.getLastUpdatedAt(), application.getNotes(), matchScore,
                    opportunity == null ? null : opportunity.getApplicationDeadline(),
                    days, nextStep(application.getStatus()), history,
                    application.getResumeId(), application.getCoverLetter(),
                    application.getReviewedAt(), application.getWithdrawnAt());
        }).toList();
    }

    private OpportunityApplicationDTO toDto(Long userId, OpportunityApplication application) {
        Opportunity opportunity = opportunityRepository.findById(application.getOpportunityId())
                .orElse(null);
        String companyName = opportunity == null || opportunity.getCompanyId() == null ? null
                : companyRepository.findById(opportunity.getCompanyId()).map(com.studentos.placement.entity.Company::getName)
                        .orElse(null);
        Integer matchScore = opportunity == null ? null
                : matchService.match(userId, opportunity).overallMatch();
        List<OpportunityApplicationDTO.HistoryEntry> history = historyRepository
                .findByApplicationIdOrderByChangedAtAsc(application.getId()).stream()
                .map(h -> new OpportunityApplicationDTO.HistoryEntry(h.getFromStatus(),
                        h.getToStatus(), h.getChangedAt(), h.getNotes()))
                .toList();
        Long days = opportunity == null || opportunity.getApplicationDeadline() == null ? null
                : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(),
                        opportunity.getApplicationDeadline().toLocalDate());
        return new OpportunityApplicationDTO(application.getId(),
                application.getOpportunityId(),
                opportunity == null ? "Unknown opportunity" : opportunity.getTitle(),
                companyName, application.getStatus(), application.getAppliedAt(),
                application.getLastUpdatedAt(), application.getNotes(), matchScore,
                opportunity == null ? null : opportunity.getApplicationDeadline(),
                days, nextStep(application.getStatus()), history,
                application.getResumeId(), application.getCoverLetter(),
                application.getReviewedAt(), application.getWithdrawnAt());
    }

    private static String nextStep(OpportunityApplication.Status status) {
        return switch (status) {
            case INTERESTED -> "Complete your external application";
            case APPLIED -> "Awaiting the organization's response";
            case ASSESSMENT -> "Prepare for the assessment";
            case SHORTLISTED -> "Prepare for the interview";
            case INTERVIEW -> "Attend your interview";
            case OFFERED -> "Review the offer";
            case SELECTED -> "Record offer details in Placement";
            case REJECTED -> "Look for other opportunities";
            case WITHDRAWN -> "Application withdrawn";
        };
    }

    private static ApplicationPreparationDTO.ChecklistItem item(String key, String status, String detail) {
        return new ApplicationPreparationDTO.ChecklistItem(key, labelFor(key), status, detail);
    }

    private static String labelFor(String key) {
        return switch (key) {
            case "RESUME" -> "Resume reviewed";
            case "REQUIREMENTS" -> "Opportunity requirements reviewed";
            case "SKILLS" -> "Required skills checked";
            case "PROJECTS" -> "Portfolio reviewed";
            case "INTERVIEW" -> "Interview preparation";
            default -> key;
        };
    }

    private static String advisorDecision(OpportunityMatchDTO match, Opportunity opportunity) {
        if ("INSUFFICIENT_DATA".equals(match.matchLevel())) return "Insufficient Data";
        if ("NOT_ELIGIBLE".equals(match.eligibilityStatus())) return "Needs Review";
        if (opportunity.effectiveStatus(LocalDateTime.now()) != Opportunity.Status.ACTIVE) return "Needs Review";
        if (match.overallMatch() >= 75 && match.missingSkills().isEmpty()) return "Apply";
        if (match.overallMatch() >= 55) return "Consider Applying";
        return "Needs Review";
    }

    private static String advisorExplanation(String decision, OpportunityMatchDTO match, Opportunity opportunity) {
        if ("Insufficient Data".equals(decision)) {
            return "Complete your profile/resume to calculate a reliable application recommendation.";
        }
        if (opportunity.effectiveStatus(LocalDateTime.now()) != Opportunity.Status.ACTIVE) {
            return "This opportunity is not currently open for applications.";
        }
        if (!match.missingSkills().isEmpty()) {
            return decision + ". You match parts of the role, with potential gaps in "
                    + String.join(", ", match.missingSkills()) + ".";
        }
        return decision + ". Your current profile has a " + match.overallMatch()
                + "% deterministic match against the stored opportunity requirements.";
    }

    private static boolean isStaff(UserPrincipal actor) {
        if (actor == null) return false;
        String role = actor.role();
        return "ADMIN".equals(role) || "SUPER_ADMIN".equals(role) || "PLACEMENT_ADMIN".equals(role) || "MODERATOR".equals(role);
    }

    private static String clean(String value, int max, String fallback) {
        if (value == null || value.isBlank()) return fallback;
        String clean = value.replace("<", "&lt;").replace(">", "&gt;").trim();
        return clean.length() > max ? clean.substring(0, max) : clean;
    }

    public record ApplyRequest(Long resumeId, String coverLetter) {}
    public record ApplyResult(Long applicationId, String status, String externalUrl) {}
    public record StatusUpdateRequest(String status, String notes) {}
    public record CreateRequest(Long opportunityId, Long resumeId, String coverLetter) {}
    public record EventRequest(String status, String notes) {}
    public record PatchRequest(String status, String notes) {}
}

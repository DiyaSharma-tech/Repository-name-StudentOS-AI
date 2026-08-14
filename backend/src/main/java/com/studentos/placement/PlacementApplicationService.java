package com.studentos.placement;

import com.studentos.auth.User;
import com.studentos.auth.UserRepository;
import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.AdminApplicationDTO;
import com.studentos.placement.dto.ApplicationDTO;
import com.studentos.placement.dto.ApplicationDetailDTO;
import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.placement.dto.PlacementDriveDTO;
import com.studentos.placement.entity.ApplicationStatusHistory;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.PlacementApplication;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.entity.PlacementInterviewRound;
import com.studentos.placement.entity.PlacementOffer;
import com.studentos.placement.repository.ApplicationStatusHistoryRepository;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.PlacementApplicationRepository;
import com.studentos.placement.repository.PlacementDriveRepository;
import com.studentos.placement.repository.PlacementInterviewRoundRepository;
import com.studentos.placement.repository.PlacementOfferRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * Application engine (US-PLACE-07/08/09, sections 24-34, 53, 63-66).
 *
 * Student apply flow (transactional, section 63):
 *   authenticate -> load drive -> check status -> check deadline
 *   -> backend eligibility (never the frontend's) -> duplicate check
 *   -> create application -> status history -> notification
 *
 * Status changes are an AUTHORIZED workflow only (sections 32, 65): the
 * student can view/apply/withdraw; placement/admin workflows perform the
 * rest through the admin endpoints. A student can never mark themselves
 * SELECTED/OFFERED/REJECTED.
 */
@Service
public class PlacementApplicationService {

    private final PlacementApplicationRepository applicationRepository;
    private final PlacementDriveRepository driveRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationStatusHistoryRepository historyRepository;
    private final PlacementInterviewRoundRepository roundRepository;
    private final PlacementOfferRepository offerRepository;
    private final UserRepository userRepository;
    private final EligibilityService eligibilityService;
    private final PlacementNotificationService notificationService;

    public PlacementApplicationService(PlacementApplicationRepository applicationRepository,
                                       PlacementDriveRepository driveRepository,
                                       CompanyRepository companyRepository,
                                       ApplicationStatusHistoryRepository historyRepository,
                                       PlacementInterviewRoundRepository roundRepository,
                                       PlacementOfferRepository offerRepository,
                                       UserRepository userRepository,
                                       EligibilityService eligibilityService,
                                       PlacementNotificationService notificationService) {
        this.applicationRepository = applicationRepository;
        this.driveRepository = driveRepository;
        this.companyRepository = companyRepository;
        this.historyRepository = historyRepository;
        this.roundRepository = roundRepository;
        this.offerRepository = offerRepository;
        this.userRepository = userRepository;
        this.eligibilityService = eligibilityService;
        this.notificationService = notificationService;
    }

    // ------------------------------------------------------------------
    // Student-facing
    // ------------------------------------------------------------------

    @Transactional
    public ApplicationDTO apply(Long userId, Long driveId) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));

        if (drive.getStatus() != PlacementDrive.Status.OPEN) {
            if (drive.getStatus() == PlacementDrive.Status.UPCOMING) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "This drive is upcoming - applications open when the drive starts.");
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "This placement drive is closed.");
        }
        if (drive.getApplicationDeadline() != null
                && drive.getApplicationDeadline().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Application deadline has passed.");
        }

        // Eligibility is always recomputed by the backend - the frontend
        // result is never trusted (section 26, step 6).
        EligibilityDTO eligibility = eligibilityService.checkDrive(userId, drive);
        if (!eligibility.eligible()) {
            if ("UNKNOWN".equals(eligibility.status())) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Eligibility could not be verified - complete your academic profile (CGPA, backlogs, branch) and try again.");
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "You are not eligible for this placement drive.");
        }

        if (applicationRepository.findByUserIdAndDriveId(userId, driveId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already applied to this drive.");
        }

        PlacementApplication application = new PlacementApplication();
        application.setUserId(userId);
        application.setDriveId(driveId);
        application.setStatus(PlacementApplication.Status.APPLIED);
        try {
            application = applicationRepository.save(application);
        } catch (DataIntegrityViolationException ex) {
            // UNIQUE(user_id, drive_id) race guard
            throw new ApiException(HttpStatus.CONFLICT, "You have already applied to this drive.");
        }

        addHistory(application, "NOT_APPLIED", PlacementApplication.Status.APPLIED.name(), null);
        notificationService.notify(userId, "APPLICATION_SUBMITTED",
                "Application submitted",
                "Your application for " + drive.getTitle() + " (" + drive.getRole() + ") has been submitted.",
                application.getId());
        return toDto(userId, application);
    }

    @Transactional
    public void withdraw(Long userId, Long applicationId) {
        PlacementApplication application = owned(userId, applicationId);
        if (application.getStatus() != PlacementApplication.Status.APPLIED
                && application.getStatus() != PlacementApplication.Status.SHORTLISTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "This application can no longer be withdrawn in its current state (" + application.getStatus() + ").");
        }
        PlacementApplication.Status old = application.getStatus();
        application.setStatus(PlacementApplication.Status.WITHDRAWN);
        application.setWithdrawnAt(LocalDateTime.now());
        applicationRepository.save(application);
        addHistory(application, old.name(), PlacementApplication.Status.WITHDRAWN.name(),
                "Withdrawn by student");
        notificationService.notify(userId, "APPLICATION_WITHDRAWN",
                "Application withdrawn",
                "Your application for " + driveTitle(application.getDriveId()) + " was withdrawn.",
                application.getId());
    }

    @Transactional(readOnly = true)
    public List<ApplicationDTO> listFor(Long userId) {
        return applicationRepository.findByUserIdOrderByAppliedAtDesc(userId).stream()
                .map(a -> toDto(userId, a))
                .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationDetailDTO detailFor(Long userId, Long applicationId) {
        PlacementApplication application = owned(userId, applicationId);
        return detailForApplication(application);
    }

    /**
     * Placement-office view - no ownership check (admin/placement staff).
     */
    @Transactional(readOnly = true)
    public ApplicationDetailDTO adminDetail(Long applicationId) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        return detailForApplication(application);
    }

    private ApplicationDetailDTO detailForApplication(PlacementApplication application) {
        Long applicationId = application.getId();
        Company company = companyRepository.findById(
                driveRepository.findById(application.getDriveId()).map(PlacementDrive::getCompanyId)
                        .orElse(-1L)).orElse(null);
        PlacementDrive drive = driveRepository.findById(application.getDriveId()).orElse(null);

        List<ApplicationDetailDTO.StatusHistoryEntry> timeline =
                historyRepository.findByApplicationIdOrderByChangedAtAsc(applicationId).stream()
                        .map(h -> new ApplicationDetailDTO.StatusHistoryEntry(
                                h.getOldStatus(), h.getNewStatus(), h.getChangedAt(), h.getNotes()))
                        .toList();

        List<ApplicationDetailDTO.InterviewRoundEntry> rounds =
                roundRepository.findByApplicationIdOrderByRoundNumberAsc(applicationId).stream()
                        .map(r -> new ApplicationDetailDTO.InterviewRoundEntry(
                                r.getId(), r.getRoundNumber(), r.getRoundType().name(),
                                r.getScheduledAt(), r.getStatus().name(), r.getResult(), r.getFeedback()))
                        .toList();

        ApplicationDetailDTO.OfferEntry offer = offerRepository.findByApplicationId(applicationId)
                .map(o -> new ApplicationDetailDTO.OfferEntry(
                        o.getId(), o.getRole(),
                        o.getSalary() == null ? null : o.getSalary().stripTrailingZeros().toPlainString(),
                        o.getLocation(), o.getOfferDate() == null ? null : o.getOfferDate().atStartOfDay(),
                        o.getJoiningDate() == null ? null : o.getJoiningDate().atStartOfDay(),
                        o.getStatus().name()))
                .orElse(null);

        return new ApplicationDetailDTO(
                application.getId(),
                company == null ? "Unknown Company" : company.getName(),
                company == null ? null : company.getIndustry(),
                drive == null ? null : drive.getRole(),
                drive == null ? null : drive.getTitle(),
                drive == null ? null : drive.getLocation(),
                application.getStatus().name(),
                application.getAppliedAt(), application.getLastUpdatedAt(),
                application.getWithdrawnAt(), application.getNotes(),
                timeline, rounds, offer);
    }

    // ------------------------------------------------------------------
    // Authorized workflow (placement/admin). The student API surface has
    // no way to reach these - they are only exposed under /api/admin/**.
    // ------------------------------------------------------------------

    @Transactional
    public PlacementApplication changeStatus(Long applicationId, PlacementApplication.Status newStatus,
                                             String notes, String actor) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        PlacementApplication.Status old = application.getStatus();
        if (old == newStatus) {
            return application;
        }
        if (!ALLOWED_TRANSITIONS.getOrDefault(old, Set.of()).contains(newStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Status change " + old + " -> " + newStatus + " is not part of the placement workflow.");
        }
        application.setStatus(newStatus);
        applicationRepository.save(application);
        addHistory(application, old.name(), newStatus.name(), notes);
        String message = switch (newStatus) {
            case SHORTLISTED -> "Your application for " + driveTitle(application.getDriveId())
                    + " was shortlisted.";
            case ASSESSMENT -> "You have been invited to an assessment for "
                    + driveTitle(application.getDriveId()) + ".";
            case INTERVIEW -> "You have been shortlisted for interviews at "
                    + driveTitle(application.getDriveId()) + ".";
            case SELECTED -> "Congratulations! You have been selected for "
                    + driveTitle(application.getDriveId()) + ".";
            case REJECTED -> "Update on your application for "
                    + driveTitle(application.getDriveId()) + ": the company has moved on with other candidates.";
            case OFFERED -> "You have received an offer from " + driveTitle(application.getDriveId()) + "!";
            case WITHDRAWN -> "Your application for " + driveTitle(application.getDriveId())
                    + " was withdrawn (by " + actor + ").";
            default -> "Your application status for " + driveTitle(application.getDriveId())
                    + " changed to " + newStatus + ".";
        };
        notificationService.notify(application.getUserId(), "APPLICATION_STATUS_CHANGED",
                "Application status: " + newStatus, message, application.getId());
        return application;
    }

    @Transactional
    public PlacementInterviewRound scheduleRound(Long applicationId,
                                                 PlacementInterviewRound.RoundType type,
                                                 LocalDateTime scheduledAt,
                                                 String actor) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        int nextNumber = (int) roundRepository.countByApplicationId(applicationId) + 1;
        PlacementInterviewRound round = new PlacementInterviewRound();
        round.setApplicationId(applicationId);
        round.setRoundNumber(nextNumber);
        round.setRoundType(type);
        round.setScheduledAt(scheduledAt);
        round.setStatus(PlacementInterviewRound.RoundStatus.SCHEDULED);
        round = roundRepository.save(round);
        notificationService.notify(application.getUserId(), "INTERVIEW_SCHEDULED",
                "Interview scheduled",
                "Your " + type + " interview for " + driveTitle(application.getDriveId())
                        + " is scheduled" + (scheduledAt == null ? " (time to be confirmed)." : " for " + scheduledAt + "."),
                application.getId());
        return round;
    }

    @Transactional
    public PlacementInterviewRound updateRound(Long roundId, Long actorUserId,
                                               PlacementInterviewRound.RoundStatus status,
                                               String result, String feedback) {
        PlacementInterviewRound round = roundRepository.findById(roundId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview round not found"));
        round.setStatus(status);
        round.setResult(result);
        round.setFeedback(feedback);
        round = roundRepository.save(round);
        PlacementApplication application = applicationRepository.findById(round.getApplicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (status == PlacementInterviewRound.RoundStatus.COMPLETED) {
            notificationService.notify(application.getUserId(), "INTERVIEW_COMPLETED",
                    "Interview completed",
                    "Your " + round.getRoundType() + " round for "
                            + driveTitle(application.getDriveId()) + " has been marked completed.",
                    application.getId());
        }
        return round;
    }

    @Transactional
    public PlacementOffer createOffer(Long applicationId, String role, BigDecimal salary,
                                      String location, LocalDate offerDate, LocalDate joiningDate) {
        PlacementApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        if (offerRepository.findByApplicationId(applicationId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "An offer already exists for this application.");
        }
        PlacementOffer offer = new PlacementOffer();
        offer.setApplicationId(applicationId);
        offer.setRole(role);
        offer.setSalary(salary);
        offer.setLocation(location);
        offer.setOfferDate(offerDate);
        offer.setJoiningDate(joiningDate);
        offer.setStatus(PlacementOffer.OfferStatus.RECEIVED);
        offer = offerRepository.save(offer);
        changeStatus(applicationId, PlacementApplication.Status.OFFERED, "Offer received", "placement-admin");
        return offer;
    }

    @Transactional
    public PlacementOffer updateOffer(Long offerId, PlacementOffer.OfferStatus status) {
        PlacementOffer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        offer.setStatus(status);
        return offerRepository.save(offer);
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static final java.util.Map<PlacementApplication.Status, java.util.Set<PlacementApplication.Status>> ALLOWED_TRANSITIONS =
            java.util.Map.of(
                    PlacementApplication.Status.APPLIED,
                    java.util.Set.of(PlacementApplication.Status.SHORTLISTED,
                            PlacementApplication.Status.REJECTED),
                    PlacementApplication.Status.SHORTLISTED,
                    java.util.Set.of(PlacementApplication.Status.ASSESSMENT,
                            PlacementApplication.Status.REJECTED),
                    PlacementApplication.Status.ASSESSMENT,
                    java.util.Set.of(PlacementApplication.Status.INTERVIEW,
                            PlacementApplication.Status.REJECTED),
                    PlacementApplication.Status.INTERVIEW,
                    java.util.Set.of(PlacementApplication.Status.SELECTED,
                            PlacementApplication.Status.REJECTED),
                    PlacementApplication.Status.SELECTED,
                    java.util.Set.of(PlacementApplication.Status.OFFERED,
                            PlacementApplication.Status.REJECTED),
                    PlacementApplication.Status.REJECTED, java.util.Set.of(),
                    PlacementApplication.Status.WITHDRAWN, java.util.Set.of(),
                    PlacementApplication.Status.OFFERED, java.util.Set.of());

    private PlacementApplication owned(Long userId, Long applicationId) {
        return applicationRepository.findByIdAndUserId(applicationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private void addHistory(PlacementApplication application, String oldStatus, String newStatus, String notes) {
        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setApplicationId(application.getId());
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNotes(notes);
        historyRepository.save(history);
    }

    /**
     * Placement-office view of an application row (student identity included).
     */
    public AdminApplicationDTO toAdminView(PlacementApplication a) {
        User user = userRepository.findById(a.getUserId()).orElse(null);
        PlacementDrive drive = driveRepository.findById(a.getDriveId()).orElse(null);
        return new AdminApplicationDTO(
                a.getId(), a.getDriveId(),
                drive == null ? null : drive.getTitle(),
                drive == null ? null : drive.getRole(),
                user == null ? "Unknown Student" : user.getName(),
                user == null ? null : user.getEmail(),
                a.getStatus().name(), a.getAppliedAt(), a.getLastUpdatedAt());
    }

    private ApplicationDTO toDto(Long userId, PlacementApplication a) {        PlacementDrive drive = driveRepository.findById(a.getDriveId()).orElse(null);
        Company company = drive == null ? null
                : companyRepository.findById(drive.getCompanyId()).orElse(null);
        return new ApplicationDTO(
                a.getId(), a.getDriveId(),
                company == null ? "Unknown Company" : company.getName(),
                company == null ? null : company.getIndustry(),
                drive == null ? null : drive.getRole(),
                drive == null ? null : drive.getTitle(),
                a.getStatus().name(), a.getAppliedAt(), a.getLastUpdatedAt(),
                nextStep(a.getStatus()));
    }

    /**
     * Rule-based next step hint per status (deterministic, no AI).
     */
    private String nextStep(PlacementApplication.Status status) {
        return switch (status) {
            case APPLIED -> "Awaiting shortlist decision.";
            case SHORTLISTED -> "Prepare for the assessment round.";
            case ASSESSMENT -> "Assessment in progress - prepare your coding fundamentals.";
            case INTERVIEW -> "Attend the scheduled interview round.";
            case SELECTED -> "Awaiting offer details.";
            case OFFERED -> "Review the offer and respond.";
            case REJECTED -> "Review feedback and try again in the next drive.";
            case WITHDRAWN -> "Application closed.";
        };
    }

    private String driveTitle(Long driveId) {
        return driveRepository.findById(driveId).map(PlacementDrive::getTitle).orElse("the drive");
    }
}

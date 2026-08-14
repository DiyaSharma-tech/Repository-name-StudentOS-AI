package com.studentos.placement;

import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.AdminApplicationDTO;
import com.studentos.placement.dto.AdminDriveDTO;
import com.studentos.placement.dto.DriveUpsertRequest;
import com.studentos.placement.dto.PlacementAnalyticsDTO;
import com.studentos.placement.dto.PlacementDashboardDTO;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.PlacementApplication;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.PlacementApplicationRepository;
import com.studentos.placement.repository.PlacementDriveRepository;
import com.studentos.placement.repository.PlacementOfferRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Placement office / admin workflows (US-PLACE-10/11/13, sections 25-34).
 * Exposed only under /api/admin/placement/**, which the security config
 * restricts to ADMIN. Drive lifecycle, candidate pipeline review, and the
 * dashboard analytics all live here.
 */
@Service
public class PlacementAdminService {

    private static final Map<PlacementDrive.Status, Set<PlacementDrive.Status>> DRIVE_TRANSITIONS = Map.of(
            PlacementDrive.Status.UPCOMING, Set.of(PlacementDrive.Status.OPEN, PlacementDrive.Status.CANCELLED),
            PlacementDrive.Status.OPEN, Set.of(PlacementDrive.Status.CLOSED, PlacementDrive.Status.CANCELLED),
            PlacementDrive.Status.CLOSED, Set.of(PlacementDrive.Status.COMPLETED, PlacementDrive.Status.CANCELLED),
            PlacementDrive.Status.COMPLETED, Set.of(),
            PlacementDrive.Status.CANCELLED, Set.of());

    private final PlacementDriveRepository driveRepository;
    private final CompanyRepository companyRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final PlacementOfferRepository offerRepository;
    private final PlacementApplicationService applicationService;

    public PlacementAdminService(PlacementDriveRepository driveRepository,
                                 CompanyRepository companyRepository,
                                 PlacementApplicationRepository applicationRepository,
                                 PlacementOfferRepository offerRepository,
                                 PlacementApplicationService applicationService) {
        this.driveRepository = driveRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.offerRepository = offerRepository;
        this.applicationService = applicationService;
    }

    // ------------------------------------------------------------------
    // Drive lifecycle
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AdminDriveDTO> listAllDrives() {
        return driveRepository.findAllByOrderByApplicationDeadlineAsc().stream()
                .map(d -> {
                    Company company = companyRepository.findById(d.getCompanyId()).orElse(null);
                    return new AdminDriveDTO(
                            d.getId(), d.getCompanyId(),
                            company == null ? "Unknown Company" : company.getName(),
                            d.getTitle(), d.getRole(), d.getLocation(), d.getDriveType(),
                            d.getStartDate(), d.getEndDate(), d.getApplicationDeadline(),
                            d.getStatus().name(), d.getMinimumCgpa(), d.getMaximumBacklogs(),
                            d.getRequiredDegree(), d.getRequiredBranch(), d.getRequiredSkills(),
                            d.getSalaryMin(), d.getSalaryMax(), d.getDescription());
                })
                .toList();
    }

    @Transactional
    public PlacementDrive createDrive(DriveUpsertRequest request) {
        Company company = requireActiveCompany(request.companyId());
        PlacementDrive drive = new PlacementDrive();
        apply(drive, request);
        drive.setCompanyId(company.getId());
        return driveRepository.save(drive);
    }

    @Transactional
    public PlacementDrive updateDrive(Long driveId, DriveUpsertRequest request) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));
        if (drive.getStatus() == PlacementDrive.Status.CANCELLED
                || drive.getStatus() == PlacementDrive.Status.COMPLETED) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "A " + drive.getStatus().name() + " drive cannot be edited.");
        }
        Company company = requireActiveCompany(request.companyId());
        apply(drive, request);
        drive.setCompanyId(company.getId());
        return driveRepository.save(drive);
    }

    @Transactional
    public PlacementDrive changeDriveStatus(Long driveId, String status) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));
        PlacementDrive.Status target;
        try {
            target = PlacementDrive.Status.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid drive status: " + status);
        }
        if (!DRIVE_TRANSITIONS.getOrDefault(drive.getStatus(), Set.of()).contains(target)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Drive status change " + drive.getStatus() + " -> " + target
                            + " is not part of the lifecycle.");
        }
        drive.setStatus(target);
        return driveRepository.save(drive);
    }

    @Transactional
    public void deleteDrive(Long driveId) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));
        if (!applicationRepository.findByDriveId(driveId).isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Applications exist for this drive - it cannot be deleted. Cancel or complete it instead.");
        }
        driveRepository.delete(drive);
    }

    // ------------------------------------------------------------------
    // Candidate pipeline (placement office)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AdminApplicationDTO> listApplications(Long driveId, String status) {
        List<PlacementApplication> applications;
        if (driveId != null) {
            applications = applicationRepository.findByDriveId(driveId);
        } else if (status != null && !status.isBlank()) {
            applications = applicationRepository.findByStatus(parseApplicationStatus(status));
        } else {
            applications = applicationRepository.findAll();
        }
        return applications.stream()
                .map(applicationService::toAdminView)
                .toList();
    }

    // ------------------------------------------------------------------
    // Dashboard analytics (US-PLACE-12)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PlacementDashboardDTO dashboard() {
        long applications = applicationRepository.count();
        long shortlisted = countInStatus(PlacementApplication.Status.SHORTLISTED)
                + countInStatus(PlacementApplication.Status.ASSESSMENT)
                + countInStatus(PlacementApplication.Status.INTERVIEW)
                + countInStatus(PlacementApplication.Status.SELECTED)
                + countInStatus(PlacementApplication.Status.OFFERED);
        long interviews = countInStatus(PlacementApplication.Status.INTERVIEW)
                + countInStatus(PlacementApplication.Status.SELECTED)
                + countInStatus(PlacementApplication.Status.OFFERED);
        long offers = offerRepository.count();
        long rejected = countInStatus(PlacementApplication.Status.REJECTED);
        PlacementAnalyticsDTO analytics = new PlacementAnalyticsDTO(
                applications, shortlisted, interviews, offers, rejected,
                rate(shortlisted, applications), rate(interviews, applications), rate(offers, applications));
        long openDrives = driveRepository.countByStatus(PlacementDrive.Status.OPEN);
        return new PlacementDashboardDTO(analytics, openDrives,
                driveRepository.count(), companyRepository.count());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Company requireActiveCompany(Long companyId) {
        return companyRepository.findById(companyId)
                .filter(Company::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found or inactive"));
    }

    private static void apply(PlacementDrive drive, DriveUpsertRequest r) {
        drive.setTitle(r.title());
        drive.setRole(r.role());
        drive.setDescription(r.description());
        drive.setLocation(r.location());
        drive.setDriveType(r.driveType() == null || r.driveType().isBlank() ? "ON_CAMPUS" : r.driveType());
        drive.setStartDate(r.startDate());
        drive.setEndDate(r.endDate());
        drive.setApplicationDeadline(r.applicationDeadline());
        drive.setMinimumCgpa(r.minimumCgpa());
        drive.setMaximumBacklogs(r.maximumBacklogs());
        drive.setRequiredDegree(r.requiredDegree());
        drive.setRequiredBranch(r.requiredBranch());
        drive.setRequiredSkills(r.requiredSkills() == null ? List.of() : r.requiredSkills());
        drive.setSalaryMin(r.salaryMin());
        drive.setSalaryMax(r.salaryMax());
    }

    private long countInStatus(PlacementApplication.Status status) {
        return applicationRepository.countByStatus(status);
    }

    private static int rate(long part, long total) {
        return total == 0 ? 0 : (int) Math.round(part * 100.0 / total);
    }

    private static PlacementApplication.Status parseApplicationStatus(String status) {
        try {
            return PlacementApplication.Status.valueOf(status.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid application status: " + status);
        }
    }
}

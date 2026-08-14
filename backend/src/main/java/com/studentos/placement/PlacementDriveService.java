package com.studentos.placement;

import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.EligibilityDTO;
import com.studentos.placement.dto.PlacementDriveDTO;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.PlacementApplicationRepository;
import com.studentos.placement.repository.PlacementDriveRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Placement drives (US-PLACE-06). Active/relevant drives (OPEN + UPCOMING)
 * are returned by default; other statuses only when explicitly requested.
 */
@Service
public class PlacementDriveService {

    private static final int MAX_PAGE_SIZE = 50;

    private final PlacementDriveRepository driveRepository;
    private final CompanyRepository companyRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final EligibilityService eligibilityService;

    public PlacementDriveService(PlacementDriveRepository driveRepository,
                                 CompanyRepository companyRepository,
                                 PlacementApplicationRepository applicationRepository,
                                 EligibilityService eligibilityService) {
        this.driveRepository = driveRepository;
        this.companyRepository = companyRepository;
        this.applicationRepository = applicationRepository;
        this.eligibilityService = eligibilityService;
    }

    @Transactional(readOnly = true)
    public Page<PlacementDriveDTO> listDrives(Long userId, String company, String role, String location,
                                              String status, boolean eligibleOnly, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE),
                Sort.by("applicationDeadline").ascending());
        PlacementDrive.Status statusEnum = null;
        if (status != null && !status.isBlank()) {
            try {
                statusEnum = PlacementDrive.Status.valueOf(status.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid drive status: " + status);
            }
        }
        Long companyId = null;
        if (company != null && !company.isBlank()) {
            Company c = companyRepository.findByNameLike("%" + company.trim() + "%")
                    .stream().findFirst().orElse(null);
            if (c != null) {
                companyId = c.getId();
            }
        }
        Page<PlacementDrive> pageResult = driveRepository.search(companyId, blankToNull(role),
                blankToNull(location), null, statusEnum, pageable);
        if (!eligibleOnly) {
            return pageResult.map(d -> toDto(userId, d));
        }
        // Eligibility is a per-student, deterministic computation - it cannot
        // run in SQL. Fetch a bounded candidate window and filter in memory.
        Pageable window = PageRequest.of(0, 200, Sort.by("applicationDeadline").ascending());
        List<PlacementDrive> eligible = driveRepository
                .search(companyId, blankToNull(role), blankToNull(location), null, statusEnum, window)
                .stream()
                .filter(d -> eligibilityService.checkDrive(userId, d).eligible())
                .toList();
        int from = Math.min(page * size, eligible.size());
        int to = Math.min(from + size, eligible.size());
        List<PlacementDriveDTO> slice = eligible.subList(from, to).stream()
                .map(d -> toDto(userId, d))
                .toList();
        return new PageImpl<>(slice, pageable, eligible.size());
    }

    @Transactional(readOnly = true)
    public PlacementDriveDTO driveDetail(Long userId, Long driveId) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));
        return toDto(userId, drive);
    }

    @Transactional(readOnly = true)
    public EligibilityDTO driveEligibility(Long userId, Long driveId) {
        PlacementDrive drive = driveRepository.findById(driveId)
                .orElseThrow(() -> new ResourceNotFoundException("Placement drive not found"));
        return eligibilityService.checkDrive(userId, drive);
    }

    private PlacementDriveDTO toDto(Long userId, PlacementDrive d) {
        Company company = companyRepository.findById(d.getCompanyId()).orElse(null);
        EligibilityDTO eligibility = eligibilityService.checkDrive(userId, d);
        boolean applied = applicationRepository.findByUserIdAndDriveId(userId, d.getId()).isPresent();
        return PlacementDriveDTO.from(d,
                company == null ? "Unknown Company" : company.getName(),
                company == null ? null : company.getIndustry(),
                eligibility.status(), applied);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

package com.studentos.placement;

import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.CompanyDTO;
import com.studentos.placement.dto.CompanyDetailDTO;
import com.studentos.placement.dto.PlacementDriveDTO;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.CompanyRequirement;
import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.CompanyRequirementRepository;
import com.studentos.placement.repository.PlacementDriveRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Company catalog (US-PLACE-03/04). Only public company information is
 * exposed - never internal/administrative data.
 */
@Service
public class CompanyService {

    private static final int MAX_PAGE_SIZE = 50;

    private final CompanyRepository companyRepository;
    private final CompanyRequirementRepository requirementRepository;
    private final PlacementDriveRepository driveRepository;

    public CompanyService(CompanyRepository companyRepository,
                          CompanyRequirementRepository requirementRepository,
                          PlacementDriveRepository driveRepository) {
        this.companyRepository = companyRepository;
        this.requirementRepository = requirementRepository;
        this.driveRepository = driveRepository;
    }

    @Transactional(readOnly = true)
    public Page<CompanyDTO> listCompanies(String q, String industry, String location, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), MAX_PAGE_SIZE),
                Sort.by("name"));
        return companyRepository.search(blankToNull(q), blankToNull(industry), blankToNull(location), pageable)
                .map(c -> CompanyDTO.from(c, openDriveCount(c.getId())));
    }

    @Transactional(readOnly = true)
    public CompanyDetailDTO companyDetail(Long companyId) {
        Company company = companyRepository.findById(companyId)
                .filter(Company::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        CompanyRequirement req = requirementRepository.findByCompanyId(companyId).orElse(null);
        CompanyDetailDTO.RequirementInfo info = req == null
                ? new CompanyDetailDTO.RequirementInfo(null, null, null, null, null, List.of(), List.of(), null)
                : new CompanyDetailDTO.RequirementInfo(
                req.getMinimumCgpa(), req.getMaximumBacklogs(), req.getRequiredDegree(),
                req.getRequiredBranch(), req.getMinimumExperience(),
                req.getRequiredSkills() == null ? List.of() : req.getRequiredSkills(),
                req.getPreferredSkills() == null ? List.of() : req.getPreferredSkills(),
                req.getGraduationYear());
        List<PlacementDriveDTO> drives = driveRepository
                .findByCompanyIdOrderByApplicationDeadlineAsc(companyId).stream()
                .filter(d -> d.getStatus() == PlacementDrive.Status.OPEN
                        || d.getStatus() == PlacementDrive.Status.UPCOMING)
                .map(d -> PlacementDriveDTO.from(d, company.getName(), company.getIndustry(), null, false))
                .toList();
        return new CompanyDetailDTO(company.getId(), company.getName(), company.getDescription(),
                company.getIndustry(), company.getWebsite(), company.getLocation(),
                company.getCompanySize(), company.getLogoUrl(), info, drives);
    }

    private int openDriveCount(Long companyId) {
        return (int) driveRepository.countByCompanyIdAndStatus(companyId, PlacementDrive.Status.OPEN);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

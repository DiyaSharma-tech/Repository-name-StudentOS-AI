package com.studentos.placement;

import com.studentos.common.ApiException;
import com.studentos.common.ResourceNotFoundException;
import com.studentos.placement.dto.CompanyMatchDTO;
import com.studentos.placement.dto.CompanyTargetDTO;
import com.studentos.placement.entity.Company;
import com.studentos.placement.entity.StudentTargetCompany;
import com.studentos.placement.repository.CompanyRepository;
import com.studentos.placement.repository.StudentTargetCompanyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Student's target companies (US-PLACE-16). A watchlist that drives the
 * company match recommendations - purely a student-owned preference, it
 * never affects eligibility or the application workflow.
 */
@Service
public class TargetCompanyService {

    private final StudentTargetCompanyRepository targetRepository;
    private final CompanyRepository companyRepository;
    private final CompanyMatchService matchService;

    public TargetCompanyService(StudentTargetCompanyRepository targetRepository,
                                CompanyRepository companyRepository,
                                CompanyMatchService matchService) {
        this.targetRepository = targetRepository;
        this.companyRepository = companyRepository;
        this.matchService = matchService;
    }

    @Transactional(readOnly = true)
    public List<CompanyTargetDTO> listFor(Long userId) {
        return targetRepository.findByUserIdOrderByPriorityAsc(userId).stream()
                .map(t -> toDto(userId, t))
                .toList();
    }

    @Transactional
    public CompanyTargetDTO add(Long userId, Long companyId) {
        Company company = companyRepository.findById(companyId)
                .filter(Company::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));
        if (targetRepository.findByUserIdAndCompanyId(userId, companyId).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Company is already in your target list.");
        }
        StudentTargetCompany target = new StudentTargetCompany();
        target.setUserId(userId);
        target.setCompanyId(companyId);
        target.setPriority(targetRepository.findByUserIdOrderByPriorityAsc(userId).size() + 1);
        try {
            target = targetRepository.save(target);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "Company is already in your target list.");
        }
        return toDto(userId, target);
    }

    @Transactional
    public void remove(Long userId, Long companyId) {
        StudentTargetCompany target = targetRepository.findByUserIdAndCompanyId(userId, companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Target company not found"));
        targetRepository.delete(target);
    }

    private CompanyTargetDTO toDto(Long userId, StudentTargetCompany t) {
        Company company = companyRepository.findById(t.getCompanyId()).orElse(null);
        CompanyMatchDTO match = matchService.match(userId, t.getCompanyId());
        return new CompanyTargetDTO(
                t.getId(), t.getCompanyId(),
                company == null ? "Unknown Company" : company.getName(),
                company == null ? null : company.getIndustry(),
                t.getPriority(), match);
    }
}

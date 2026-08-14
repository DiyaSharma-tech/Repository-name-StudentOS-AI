package com.studentos.placement.repository;

import com.studentos.placement.entity.CompanyRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRequirementRepository extends JpaRepository<CompanyRequirement, Long> {

    Optional<CompanyRequirement> findByCompanyId(Long companyId);
}

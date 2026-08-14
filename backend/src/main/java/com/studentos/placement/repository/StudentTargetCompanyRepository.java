package com.studentos.placement.repository;

import com.studentos.placement.entity.StudentTargetCompany;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentTargetCompanyRepository extends JpaRepository<StudentTargetCompany, Long> {

    List<StudentTargetCompany> findByUserIdOrderByPriorityAsc(Long userId);

    Optional<StudentTargetCompany> findByUserIdAndCompanyId(Long userId, Long companyId);
}

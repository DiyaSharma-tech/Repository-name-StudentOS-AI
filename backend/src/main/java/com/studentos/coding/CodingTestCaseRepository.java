package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingTestCaseRepository extends JpaRepository<CodingTestCase, Long> {

    List<CodingTestCase> findByProblemIdAndHiddenFalseOrderByDisplayOrderAsc(Long problemId);

    List<CodingTestCase> findByProblemIdOrderByDisplayOrderAsc(Long problemId);
}

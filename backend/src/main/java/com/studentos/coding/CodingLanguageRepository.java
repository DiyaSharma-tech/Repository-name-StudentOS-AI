package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CodingLanguageRepository extends JpaRepository<CodingLanguage, Long> {

    List<CodingLanguage> findByActiveTrueOrderByIdAsc();
}

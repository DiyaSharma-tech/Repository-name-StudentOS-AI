package com.studentos.placement.repository;

import com.studentos.placement.entity.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    List<Company> findByActiveTrue();

    List<Company> findByNameLike(String name);

    @Query("SELECT c FROM Company c WHERE c.active = true "
            + "AND (:q IS NULL OR c.name LIKE CONCAT('%', :q, '%')) "
            + "AND (:industry IS NULL OR c.industry LIKE CONCAT('%', :industry, '%')) "
            + "AND (:location IS NULL OR c.location LIKE CONCAT('%', :location, '%'))")
    Page<Company> search(@Param("q") String q,
                         @Param("industry") String industry,
                         @Param("location") String location,
                         Pageable pageable);
}

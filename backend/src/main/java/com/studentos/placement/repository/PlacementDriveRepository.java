package com.studentos.placement.repository;

import com.studentos.placement.entity.PlacementDrive;
import com.studentos.placement.entity.PlacementDrive.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PlacementDriveRepository extends JpaRepository<PlacementDrive, Long> {

    List<PlacementDrive> findByCompanyId(Long companyId);

    List<PlacementDrive> findAllByOrderByApplicationDeadlineAsc();

    List<PlacementDrive> findByCompanyIdOrderByApplicationDeadlineAsc(Long companyId);

    @Query("SELECT d FROM PlacementDrive d WHERE "
            + "(:status IS NULL OR d.status = :status) "
            + "AND (:companyId IS NULL OR d.companyId = :companyId) "
            + "AND (:role IS NULL OR d.role LIKE CONCAT('%', :role, '%')) "
            + "AND (:location IS NULL OR d.location LIKE CONCAT('%', :location, '%')) "
            + "AND (:title IS NULL OR d.title LIKE CONCAT('%', :title, '%'))")
    Page<PlacementDrive> search(@Param("companyId") Long companyId,
                                @Param("role") String role,
                                @Param("location") String location,
                                @Param("title") String title,
                                @Param("status") Status status,
                                Pageable pageable);

    @Query("SELECT d FROM PlacementDrive d WHERE d.status IN :statuses "
            + "ORDER BY CASE WHEN d.applicationDeadline IS NULL THEN 1 ELSE 0 END, d.applicationDeadline ASC")
    List<PlacementDrive> findByStatusInOrderByApplicationDeadlineAsc(@Param("statuses") List<Status> statuses);

    @Query("SELECT d FROM PlacementDrive d WHERE d.status = :status AND d.startDate <= :until")
    List<PlacementDrive> findUpcomingByStatus(@Param("status") Status status, @Param("until") LocalDate until);

    long countByCompanyIdAndStatus(Long companyId, Status status);

    long countByStatus(Status status);

    long count();
}

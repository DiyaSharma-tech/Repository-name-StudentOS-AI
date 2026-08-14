package com.studentos.placement.repository;

import com.studentos.placement.entity.PlacementApplication;
import com.studentos.placement.entity.PlacementApplication.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlacementApplicationRepository extends JpaRepository<PlacementApplication, Long> {

    Optional<PlacementApplication> findByIdAndUserId(Long id, Long userId);

    Optional<PlacementApplication> findByUserIdAndDriveId(Long userId, Long driveId);

    List<PlacementApplication> findByUserIdOrderByAppliedAtDesc(Long userId);

    List<PlacementApplication> findByDriveId(Long driveId);

    List<PlacementApplication> findByStatus(Status status);

    long countByStatus(Status status);

    long countByUserId(Long userId);

    long countByUserIdAndStatus(Long userId, Status status);

    @Query("SELECT COUNT(DISTINCT a) FROM PlacementApplication a "
            + "WHERE a.userId = :userId AND a.status IN :statuses")
    long countByUserIdAndStatusIn(@Param("userId") Long userId,
                                  @Param("statuses") List<Status> statuses);
}

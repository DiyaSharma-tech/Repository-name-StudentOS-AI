package com.studentos.placement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlacementReadinessRepository extends JpaRepository<PlacementReadiness, Long> {

    Optional<PlacementReadiness> findByUserId(Long userId);
}

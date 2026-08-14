package com.studentos.placement.repository;

import com.studentos.placement.entity.PlacementOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlacementOfferRepository extends JpaRepository<PlacementOffer, Long> {

    Optional<PlacementOffer> findByApplicationId(Long applicationId);

    long countByApplicationId(Long applicationId);
}

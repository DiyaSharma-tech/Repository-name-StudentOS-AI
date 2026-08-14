package com.studentos.placement;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class JpaPlacementService implements PlacementService {

    private final PlacementReadinessRepository repository;

    public JpaPlacementService(PlacementReadinessRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlacementReadiness> getForUser(Long userId) {
        return repository.findByUserId(userId);
    }
}

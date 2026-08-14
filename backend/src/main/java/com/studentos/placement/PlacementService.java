package com.studentos.placement;

import java.util.Optional;

/**
 * Read-side view of placement readiness. Kept behind an interface so the
 * future placement module can swap in its own derivation without touching
 * the dashboard.
 */
public interface PlacementService {

    Optional<PlacementReadiness> getForUser(Long userId);
}

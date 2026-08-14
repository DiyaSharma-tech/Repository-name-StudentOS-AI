package com.studentos.roadmap;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoadmapRepository extends JpaRepository<Roadmap, Long> {

    Optional<Roadmap> findFirstByUserIdOrderByCreatedAtAsc(Long userId);

    Optional<Roadmap> findFirstByUserIdAndStatusOrderByVersionDesc(Long userId, Roadmap.Status status);

    List<Roadmap> findByUserIdAndStatusOrderByVersionDesc(Long userId, Roadmap.Status status);

    boolean existsByUserIdAndStatus(Long userId, Roadmap.Status status);
}

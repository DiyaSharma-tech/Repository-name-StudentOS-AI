package com.studentos.studyplan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudyPreferenceRepository extends JpaRepository<StudyPreference, Long> {
    Optional<StudyPreference> findByUserId(Long userId);
}

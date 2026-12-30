package com.studentos.coding;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CodingActivityDayRepository extends JpaRepository<CodingActivityDay, Long> {

    Optional<CodingActivityDay> findByUserIdAndActivityDate(Long userId, LocalDate activityDate);

    List<CodingActivityDay> findByUserIdOrderByActivityDateDesc(Long userId);

    List<CodingActivityDay> findByUserIdAndActivityDateGreaterThanEqual(Long userId, LocalDate from);

    long countByUserIdAndActivityDateGreaterThanEqual(Long userId, LocalDate from);
}

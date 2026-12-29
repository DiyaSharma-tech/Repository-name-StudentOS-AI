package com.studentos.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;

public interface PhoneOtpRepository extends JpaRepository<PhoneOtp, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PhoneOtp> findTopByUserIdOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("DELETE FROM PhoneOtp o WHERE o.user.id = :userId")
    void deleteAllForUser(@Param("userId") Long userId);
}
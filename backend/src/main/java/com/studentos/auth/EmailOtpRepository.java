package com.studentos.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmailOtp> findTopByUserIdOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("DELETE FROM EmailOtp o WHERE o.user.id = :userId")
    void deleteAllForUser(@Param("userId") Long userId);
}
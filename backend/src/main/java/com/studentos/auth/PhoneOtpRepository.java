package com.studentos.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PhoneOtpRepository extends JpaRepository<PhoneOtp, Long> {

    Optional<PhoneOtp> findTopByUserIdOrderByCreatedAtDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PhoneOtp o where o.user.id = :userId order by o.createdAt desc")
    Optional<PhoneOtp> findLatestByUserIdForUpdate(@Param("userId") Long userId);

    @Modifying
    @Query("DELETE FROM PhoneOtp o WHERE o.user.id = :userId")
    void deleteAllForUser(@Param("userId") Long userId);
}
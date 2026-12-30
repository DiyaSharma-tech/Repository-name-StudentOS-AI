package com.studentos.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :userId")
    Optional<User> findByIdForStudyPlanUpdate(@Param("userId") Long userId);

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    @Query("SELECT u FROM User u WHERE u.phone = :p1 OR u.phone = :p2 OR u.phone = :p3 OR u.phone = :p4")
    Optional<User> findByPhoneCandidates(@Param("p1") String p1,
                                         @Param("p2") String p2,
                                         @Param("p3") String p3,
                                         @Param("p4") String p4);

    boolean existsByEmail(String email);

    boolean existsByPhone(String phone);

    long countByRole(User.Role role);

    long countByStatus(User.Status status);
}

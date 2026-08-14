package com.studentos.community.repository;
import com.studentos.community.entity.BlockedUser;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BlockedUserRepository extends JpaRepository<BlockedUser, Long> {
    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
}

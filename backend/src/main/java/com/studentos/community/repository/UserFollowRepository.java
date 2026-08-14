package com.studentos.community.repository;
import com.studentos.community.entity.UserFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface UserFollowRepository extends JpaRepository<UserFollow, Long> {
    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);
    void deleteByFollowerIdAndFollowingId(Long followerId, Long followingId);
    List<UserFollow> findByFollowerId(Long followerId);
}

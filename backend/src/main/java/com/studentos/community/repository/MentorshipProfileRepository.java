package com.studentos.community.repository;
import com.studentos.community.entity.MentorshipProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface MentorshipProfileRepository extends JpaRepository<MentorshipProfile, Long> {
    Page<MentorshipProfile> findByActiveTrue(Pageable pageable);
    Optional<MentorshipProfile> findByUserId(Long userId);
}

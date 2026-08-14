package com.studentos.community.repository;

import com.studentos.community.entity.MentorshipRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MentorshipRequestRepository extends JpaRepository<MentorshipRequest, Long> {
    List<MentorshipRequest> findByMentorIdOrMenteeIdOrderByCreatedAtDesc(Long mentorId, Long menteeId);
    List<MentorshipRequest> findByMentorIdOrderByUpdatedAtDesc(Long mentorId);
    List<MentorshipRequest> findByMenteeIdOrderByUpdatedAtDesc(Long menteeId);
    boolean existsByMentorIdAndMenteeIdAndStatus(Long mentorId, Long menteeId, MentorshipRequest.Status status);
    long countByMentorIdAndStatus(Long mentorId, MentorshipRequest.Status status);
}

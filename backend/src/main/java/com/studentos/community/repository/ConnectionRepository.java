package com.studentos.community.repository;

import com.studentos.community.entity.Connection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface ConnectionRepository extends JpaRepository<Connection, Long> {
    List<Connection> findByRequesterIdOrReceiverIdOrderByUpdatedAtDesc(Long requesterId, Long receiverId);
    Optional<Connection> findByRequesterIdAndReceiverId(Long requesterId, Long receiverId);
    @Query("select c from Connection c where ((c.requesterId = :a and c.receiverId = :b) or (c.requesterId = :b and c.receiverId = :a)) and c.status in :statuses")
    List<Connection> activeBetween(Long a, Long b, List<Connection.Status> statuses);
}

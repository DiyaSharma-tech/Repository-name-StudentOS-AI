package com.studentos.xp;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface XpTransactionRepository extends JpaRepository<XpTransaction, Long> {

    @Query("SELECT COALESCE(SUM(x.amount), 0) FROM XpTransaction x WHERE x.userId = :userId")
    long sumAmountByUserId(@Param("userId") Long userId);

    @Query("SELECT x.userId, SUM(x.amount) FROM XpTransaction x GROUP BY x.userId HAVING SUM(x.amount) > 0")
    List<Object[]> sumXpGroupedByUser();

    boolean existsByUserIdAndSourceAndReferenceId(Long userId, String source, Long referenceId);
}

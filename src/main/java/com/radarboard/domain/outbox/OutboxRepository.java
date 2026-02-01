package com.radarboard.domain.outbox;

import com.radarboard.domain.outbox.OutboxEvent.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    @Query("""
            SELECT e FROM OutboxEvent e
            WHERE e.status = 'PENDING'
               OR (e.status = 'RETRY' AND e.nextRetryAt <= :now)
            ORDER BY e.createdAt ASC
            LIMIT :limit
            """)
    List<OutboxEvent> findPendingEvents(@Param("now") LocalDateTime now, @Param("limit") int limit);

    @Query("SELECT COUNT(e) FROM OutboxEvent e WHERE e.status IN ('PENDING', 'RETRY')")
    long countPendingEvents();

    @Query("SELECT COUNT(e) FROM OutboxEvent e WHERE e.status = 'FAILED'")
    long countFailedEvents();

    @Modifying
    @Query("DELETE FROM OutboxEvent e WHERE e.status = 'DONE' AND e.processedAt < :threshold")
    int deleteOldProcessedEvents(@Param("threshold") LocalDateTime threshold);

    List<OutboxEvent> findByStatus(EventStatus status);
}

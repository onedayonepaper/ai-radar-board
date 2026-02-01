package com.radarboard.domain.outbox;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId ORDER BY a.createdAt DESC")
    Page<AuditLog> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.action = :action ORDER BY a.createdAt DESC")
    List<AuditLog> findByAction(@Param("action") AuditLog.AuditAction action);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE a.createdAt >= :since
            ORDER BY a.createdAt DESC
            """)
    List<AuditLog> findRecentLogs(@Param("since") LocalDateTime since);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE a.action = 'LOGIN_FAIL' AND a.ipAddress = :ipAddress AND a.createdAt >= :since
            """)
    List<AuditLog> findRecentLoginFailures(
            @Param("ipAddress") String ipAddress,
            @Param("since") LocalDateTime since);
}

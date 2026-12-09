package com.campusfind.audit.repository;

import com.campusfind.audit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    @Query("""
            SELECT a FROM AuditLog a
            JOIN FETCH a.actor
            LEFT JOIN FETCH a.target
            ORDER BY a.createdAt DESC, a.logId DESC
            """)
    List<AuditLog> findAllWithDetailsOrderByCreatedAtDesc();

    List<AuditLog> findByActorUserIdOrderByCreatedAtDesc(Integer actorUserId);
}

package com.campusfind.repository;

import com.campusfind.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    List<AuditLog> findByActorUserIdOrderByCreatedAtDesc(Integer actorUserId);
}
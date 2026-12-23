package com.campusfind.audit.service;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.user.entity.User;

import java.util.List;

public interface AuditLogService {
    void record(User actor, String action, User target, Integer reportId, String details);

    void recordByIds(Integer actorUserId, String action, Integer targetUserId, Integer reportId, String details);

    void recordTargetByIds(Integer actorUserId, String action, String targetType, String targetId, String details);

    List<AuditLogResponse> getAuditLogs();

    List<AuditLogResponse> getAuditLogs(String action, Integer actorUserId);

    List<AuditLogResponse> getRecentAuditLogs();
}

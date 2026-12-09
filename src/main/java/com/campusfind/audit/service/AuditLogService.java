package com.campusfind.audit.service;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.user.entity.User;

import java.util.List;

public interface AuditLogService {
    void record(User actor, String action, User target, Integer reportId, String details);

    void recordByIds(Integer actorUserId, String action, Integer targetUserId, Integer reportId, String details);

    List<AuditLogResponse> getAuditLogs();

    List<AuditLogResponse> getAuditLogs(String action, Integer actorUserId);
}

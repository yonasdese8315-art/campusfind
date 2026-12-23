package com.campusfind.audit.service;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.audit.entity.AuditLog;
import com.campusfind.audit.repository.AuditLogRepository;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogServiceImpl implements AuditLogService {
    private static final int MAX_ACTION_LENGTH = 50;
    private static final int MAX_DETAILS_LENGTH = 500;

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public AuditLogServiceImpl(AuditLogRepository auditLogRepository,
                               UserRepository userRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void record(User actor, String action, User target, Integer reportId, String details) {
        if (actor == null) {
            throw new IllegalArgumentException("Audit log actor is required");
        }
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Audit log action is required");
        }

        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setAction(truncate(action.trim(), MAX_ACTION_LENGTH));
        entry.setTarget(target);
        entry.setReportId(reportId);
        if (reportId != null) {
            entry.setTargetType("ITEM_REPORT");
            entry.setTargetId(reportId.toString());
        } else if (target != null) {
            entry.setTargetType("USER");
            entry.setTargetId(target.getUserId().toString());
        }
        entry.setDetails(details == null ? null : truncate(details.trim(), MAX_DETAILS_LENGTH));
        auditLogRepository.save(entry);
    }

    @Override
    @Transactional
    public void recordByIds(Integer actorUserId, String action, Integer targetUserId, Integer reportId, String details) {
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));
        User target = targetUserId == null ? null : userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user not found"));
        record(actor, action, target, reportId, details);
    }

    @Override
    @Transactional
    public void recordTargetByIds(Integer actorUserId, String action, String targetType, String targetId, String details) {
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Actor user not found"));
        if (targetType == null || targetType.isBlank() || targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("Audit target type and ID are required");
        }
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setAction(truncate(action.trim(), MAX_ACTION_LENGTH));
        entry.setTargetType(truncate(targetType.trim().toUpperCase(), 30));
        entry.setTargetId(truncate(targetId.trim(), 64));
        entry.setDetails(details == null ? null : truncate(details.trim(), MAX_DETAILS_LENGTH));
        auditLogRepository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs() {
        return getAuditLogs(null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs(String action, Integer actorUserId) {
        String actionFilter = action == null || action.isBlank() ? null : action.trim();
        return auditLogRepository.findAllWithDetailsOrderByCreatedAtDesc().stream()
                .filter(entry -> actionFilter == null || entry.getAction().equalsIgnoreCase(actionFilter))
                .filter(entry -> actorUserId == null || entry.getActor().getUserId().equals(actorUserId))
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getRecentAuditLogs() {
        return auditLogRepository.findTop20ByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    private AuditLogResponse toResponse(AuditLog entry) {
        return new AuditLogResponse(entry.getLogId(), entry.getPublicId(),
                entry.getActor().getUserId(), entry.getActor().getEmail(), entry.getAction(),
                entry.getTarget() == null ? null : entry.getTarget().getUserId(),
                entry.getTarget() == null ? null : entry.getTarget().getEmail(), entry.getReportId(),
                entry.getTargetType(), entry.getTargetId(), entry.getDetails(), entry.getCreatedAt());
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}

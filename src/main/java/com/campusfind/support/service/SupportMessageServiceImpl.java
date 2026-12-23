package com.campusfind.support.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.support.dto.CreateSupportMessageRequest;
import com.campusfind.support.dto.SupportMessageResponse;
import com.campusfind.support.dto.UpdateSupportMessageStatusRequest;
import com.campusfind.support.entity.SupportMessage;
import com.campusfind.support.entity.SupportMessageStatus;
import com.campusfind.support.repository.SupportMessageRepository;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SupportMessageServiceImpl implements SupportMessageService {
    private final SupportMessageRepository repository;
    private final SupportMessageRateLimiter rateLimiter;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public SupportMessageServiceImpl(SupportMessageRepository repository,
                                     SupportMessageRateLimiter rateLimiter,
                                     UserRepository userRepository,
                                     AuditLogService auditLogService) {
        this.repository = repository;
        this.rateLimiter = rateLimiter;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public void submit(CreateSupportMessageRequest request, String remoteAddress) {
        // Honeypot field: acknowledge bots without storing their submission.
        if (request.website() != null && !request.website().isBlank()) return;
        if (!rateLimiter.allow(remoteAddress, System.currentTimeMillis())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many messages were sent. Please try again later.");
        }

        SupportMessage message = new SupportMessage();
        message.setSenderName(request.senderName().trim());
        message.setSenderEmail(request.senderEmail().trim().toLowerCase(Locale.ROOT));
        message.setSubject(request.subject().trim());
        message.setMessage(request.message().trim());
        message.setCaseReference(blankToNull(request.caseReference()));
        message.setStatus(SupportMessageStatus.NEW);
        repository.save(message);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupportMessageResponse> getInbox() {
        return repository.findAllByOrderBySubmittedAtDesc(PageRequest.of(0, 200))
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public SupportMessageResponse updateStatus(UUID publicId,
                                              UpdateSupportMessageStatusRequest request,
                                              Integer actorUserId) {
        SupportMessage message = repository.findByPublicId(publicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Support message not found"));
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff user not found"));
        SupportMessageStatus previousStatus = message.getStatus();
        SupportMessageStatus newStatus = request.status();
        message.setStatus(newStatus);
        if (newStatus == SupportMessageStatus.NEW) {
            message.setHandledBy(null);
            message.setHandledAt(null);
        } else {
            message.setHandledBy(actor);
            message.setHandledAt(LocalDateTime.now(ZoneOffset.UTC));
        }
        SupportMessage saved = repository.save(message);
        auditLogService.recordTargetByIds(actorUserId, "SUPPORT_MESSAGE_STATUS_CHANGED", "SUPPORT_MESSAGE",
                publicId.toString(), "Status changed from " + previousStatus + " to " + newStatus);
        return toResponse(saved);
    }

    private SupportMessageResponse toResponse(SupportMessage message) {
        return new SupportMessageResponse(
                message.getPublicId(), message.getSenderName(), message.getSenderEmail(),
                message.getSubject(), message.getMessage(), message.getCaseReference(), message.getStatus(),
                message.getSubmittedAt(), message.getUpdatedAt(),
                message.getHandledBy() == null ? null : message.getHandledBy().getFullName(),
                message.getHandledAt()
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

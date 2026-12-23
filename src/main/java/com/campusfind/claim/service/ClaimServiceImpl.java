package com.campusfind.claim.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.claim.dto.*;
import com.campusfind.claim.entity.*;
import com.campusfind.claim.repository.ClaimHistoryRepository;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.item.entity.*;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.*;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
public class ClaimServiceImpl implements ClaimService {
    private static final List<ClaimStatus> ACTIVE_STATUSES = List.of(
            ClaimStatus.PENDING, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED, ClaimStatus.APPROVED);
    private static final List<ClaimStatus> OPEN_STATUSES = List.of(
            ClaimStatus.PENDING, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);
    private static final List<ClaimStatus> ASSIGNED_STATUSES = List.of(
            ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);

    private final ClaimRepository claimRepository;
    private final ClaimHistoryRepository claimHistoryRepository;
    private final ItemReportRepository reportRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final UserRoleRepository userRoleRepository;
    private final ItemStatusHistoryService historyService;
    private final AuditLogService auditLogService;

    public ClaimServiceImpl(ClaimRepository claimRepository, ClaimHistoryRepository claimHistoryRepository,
                            ItemReportRepository reportRepository, UserRepository userRepository,
                            NotificationService notificationService, UserRoleRepository userRoleRepository,
                            ItemStatusHistoryService historyService, AuditLogService auditLogService) {
        this.claimRepository = claimRepository;
        this.claimHistoryRepository = claimHistoryRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.userRoleRepository = userRoleRepository;
        this.historyService = historyService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public ClaimResponse submitClaim(UUID reportPublicId, Integer claimantUserId, ClaimRequest request) {
        ItemReport report = lockReport(reportPublicId);
        if (report.getReportType() != ReportType.FOUND
                || report.getReviewStatus() != ReportReviewStatus.APPROVED
                || report.getCustodyStatus() != CustodyStatus.RECEIVED_IN_OFFICE
                || report.getStatus() != ItemStatus.IN_OFFICE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Claims are available only for approved found items received by the office");
        }
        User claimant = findUser(claimantUserId);
        if (report.getUser().getUserId().equals(claimantUserId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot claim an item report that you created");
        }
        if (claimRepository.existsByReport_ReportIdAndClaimant_UserIdAndStatusIn(
                report.getReportId(), claimantUserId, ACTIVE_STATUSES)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an active claim for this report");
        }
        if (claimRepository.existsByReport_ReportIdAndStatus(report.getReportId(), ClaimStatus.APPROVED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This item already has an approved claim");
        }

        Claim claim = new Claim();
        claim.setReport(report);
        claim.setClaimant(claimant);
        claim.setVerificationAnswer(request.verificationAnswer().trim());
        claim.setStatus(ClaimStatus.PENDING);
        Claim saved = claimRepository.save(claim);
        recordHistory(saved, claimant, "CLAIM_SUBMITTED", null, ClaimStatus.PENDING, null,
                "Claim submitted");
        User owner = report.getUser();
        notificationService.createNotification(claimant, report, saved, NotificationType.CLAIM_SUBMITTED,
                "Claim submitted", "Your claim for '" + report.getItemName() + "' was sent for review.");
        notificationService.createNotification(owner, report, saved, NotificationType.CLAIM_SUBMITTED,
                "New claim received", "A user submitted an ownership claim for your item '" + report.getItemName() + "'.");
        notifyOfficers(report, saved, claimantUserId, owner.getUserId(), NotificationType.CLAIM_SUBMITTED,
                "Unassigned claim", "A claim for '" + report.getItemName() + "' is waiting for an officer to take responsibility.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ClaimResponse takeResponsibility(UUID claimPublicId, Integer officerUserId) {
        Claim claim = lockClaimWithReport(claimPublicId);
        User officer = findUser(officerUserId);
        requireActiveOfficer(officer);
        if (claim.getStatus() != ClaimStatus.PENDING || claim.getAssignedOfficer() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This claim is no longer unassigned");
        }
        ClaimStatus previous = claim.getStatus();
        claim.setAssignedOfficer(officer);
        claim.setAssignedAt(now());
        claim.setStatus(ClaimStatus.ASSIGNED);
        Claim saved = claimRepository.save(claim);
        recordHistory(saved, officer, "CLAIM_ASSIGNED", previous, saved.getStatus(), officer,
                "Officer took responsibility for the claim");
        auditLogService.recordTargetByIds(officerUserId, "CLAIM_ASSIGNED", "CLAIM",
                saved.getPublicId().toString(), "Officer took responsibility for claim " + saved.getPublicId());
        notificationService.createNotification(claim.getClaimant(), claim.getReport(), saved,
                NotificationType.CLAIM_ASSIGNED, "Claim assigned",
                "An officer has taken responsibility for your claim.");
        notificationService.createNotification(officer, claim.getReport(), saved,
                NotificationType.CLAIM_ASSIGNED, "Claim assigned to you",
                "You are responsible for the claim on '" + claim.getReport().getItemName() + "'.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ClaimResponse startReview(UUID claimPublicId, Integer officerUserId) {
        Claim claim = lockClaimWithReport(claimPublicId);
        requireAssignedOfficer(claim, officerUserId);
        if (claim.getStatus() != ClaimStatus.ASSIGNED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an assigned claim can enter review");
        }
        ClaimStatus previous = claim.getStatus();
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        Claim saved = claimRepository.save(claim);
        User officer = findUser(officerUserId);
        recordHistory(saved, officer, "CLAIM_UNDER_REVIEW", previous, saved.getStatus(), officer,
                "Officer started claim review");
        auditLogService.recordTargetByIds(officerUserId, "CLAIM_UNDER_REVIEW", "CLAIM",
                saved.getPublicId().toString(), "Officer started review");
        notificationService.createNotification(claim.getClaimant(), claim.getReport(), saved,
                NotificationType.CLAIM_UNDER_REVIEW, "Claim under review",
                "An officer has started reviewing your claim.");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ClaimResponse reviewClaim(UUID claimPublicId, Integer reviewerUserId, ClaimReviewRequest request) {
        return applyOfficerReview(claimPublicId, reviewerUserId, request);
    }

    @Override
    @Transactional
    public ClaimResponse requestAdditionalInformation(UUID claimPublicId, Integer officerUserId,
                                                       ClaimReviewRequest request) {
        if (request.decision() != ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new BadRequestException("Decision must request additional information");
        }
        return applyOfficerReview(claimPublicId, officerUserId, request);
    }

    private ClaimResponse applyOfficerReview(UUID claimPublicId, Integer reviewerUserId, ClaimReviewRequest request) {
        Claim claim = lockClaimWithReport(claimPublicId);
        requireAssignedOfficer(claim, reviewerUserId);
        if (claim.getStatus() != ClaimStatus.UNDER_REVIEW) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only claims under review can be decided");
        }
        ClaimStatus decision = request.decision();
        if (decision != ClaimStatus.APPROVED && decision != ClaimStatus.REJECTED
                && decision != ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new BadRequestException("Decision must be APPROVED, REJECTED, or ADDITIONAL_INFORMATION_REQUIRED");
        }
        String note = blankToNull(request.reviewNote());
        if ((decision == ClaimStatus.REJECTED || decision == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED)
                && note == null) {
            throw new BadRequestException("A reason is required for rejection or an additional information request");
        }
        ItemReport report = claim.getReport();
        if (decision == ClaimStatus.APPROVED
                && (report.getReportType() != ReportType.FOUND
                || report.getReviewStatus() != ReportReviewStatus.APPROVED
                || report.getCustodyStatus() != CustodyStatus.RECEIVED_IN_OFFICE
                || report.getStatus() != ItemStatus.IN_OFFICE)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Only an approved found item received by the office can have a claim approved");
        }
        if (decision == ClaimStatus.APPROVED
                && claimRepository.existsByReport_ReportIdAndStatus(report.getReportId(), ClaimStatus.APPROVED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Another claim has already been approved for this report");
        }

        User officer = findUser(reviewerUserId);
        ClaimStatus previous = claim.getStatus();
        claim.setStatus(decision);
        claim.setReviewNote(note);
        if (decision == ClaimStatus.APPROVED || decision == ClaimStatus.REJECTED) {
            claim.setReviewedBy(officer);
            claim.setReviewedAt(now());
        }
        Claim saved = claimRepository.save(claim);
        recordHistory(saved, officer, actionFor(decision), previous, decision, officer, note);

        if (decision == ClaimStatus.APPROVED) {
            ItemStatus previousStatus = report.getStatus();
            report.setStatus(ItemStatus.CLAIMED);
            reportRepository.save(report);
            historyService.record(report, officer, previousStatus, ItemStatus.CLAIMED,
                    "Claim approved; item is awaiting physical release");
            closeSiblingClaims(report, saved, officer);
        }
        auditLogService.recordTargetByIds(reviewerUserId, actionFor(decision), "CLAIM",
                saved.getPublicId().toString(), note == null ? "Claim " + decision : note);
        notifyClaimantForDecision(saved, decision, note);
        return toResponse(saved);
    }

    private void closeSiblingClaims(ItemReport report, Claim winner, User officer) {
        List<Claim> others = claimRepository.findByReport_ReportIdAndStatusInAndClaimIdNotOrderByCreatedAtAsc(
                report.getReportId(), OPEN_STATUSES, winner.getClaimId());
        LocalDateTime time = now();
        for (Claim other : others) {
            ClaimStatus previous = other.getStatus();
            other.setStatus(ClaimStatus.REJECTED);
            other.setReviewedBy(officer);
            other.setReviewedAt(time);
            other.setReviewNote("Another claim was approved for this item.");
            recordHistory(other, officer, "CLAIM_AUTO_REJECTED", previous, ClaimStatus.REJECTED,
                    other.getAssignedOfficer(), other.getReviewNote());
            auditLogService.recordTargetByIds(officer.getUserId(), "CLAIM_AUTO_REJECTED", "CLAIM",
                    other.getPublicId().toString(), "Closed after another claim was approved");
            notificationService.createNotification(other.getClaimant(), report, other,
                    NotificationType.CLAIM_UPDATE, "Claim decision updated",
                    "Another claim was approved for this item, so your claim was closed.");
        }
        if (!others.isEmpty()) claimRepository.saveAll(others);
    }

    @Override
    @Transactional
    public ClaimResponse respondToAdditionalInformation(UUID claimPublicId, Integer claimantUserId, String message) {
        Claim claim = lockClaimWithReport(claimPublicId);
        if (!claim.getClaimant().getUserId().equals(claimantUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can respond only to your own claim");
        }
        if (claim.getStatus() != ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This claim is not waiting for additional information");
        }
        ClaimStatus previous = claim.getStatus();
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        Claim saved = claimRepository.save(claim);
        String response = message.trim();
        recordHistory(saved, claim.getClaimant(), "CLAIMANT_INFORMATION_RESPONSE", previous,
                ClaimStatus.UNDER_REVIEW, claim.getAssignedOfficer(), response);
        auditLogService.recordTargetByIds(claimantUserId, "CLAIMANT_INFORMATION_RESPONSE", "CLAIM",
                saved.getPublicId().toString(), "Claimant provided requested information");
        if (claim.getAssignedOfficer() != null) {
            notificationService.createNotification(claim.getAssignedOfficer(), claim.getReport(), saved,
                    NotificationType.ADDITIONAL_INFORMATION_RECEIVED, "Claimant responded",
                    "The claimant provided additional information for '" + claim.getReport().getItemName() + "'.");
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ClaimResponse reassign(UUID claimPublicId, UUID officerPublicId, Integer adminUserId, String reason) {
        Claim claim = lockClaimWithReport(claimPublicId);
        if (!OPEN_STATUSES.contains(claim.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only open claims can be assigned or reassigned");
        }
        User newOfficer = userRepository.findByPublicId(officerPublicId)
                .orElseThrow(() -> notFound("Officer account not found"));
        requireActiveOfficer(newOfficer);
        User admin = findUser(adminUserId);
        User oldOfficer = claim.getAssignedOfficer();
        ClaimStatus previous = claim.getStatus();
        claim.setAssignedOfficer(newOfficer);
        claim.setAssignedAt(now());
        claim.setStatus(ClaimStatus.ASSIGNED);
        Claim saved = claimRepository.save(claim);
        String details = "Reassigned by administrator: " + reason.trim();
        recordHistory(saved, admin, "CLAIM_REASSIGNED", previous, ClaimStatus.ASSIGNED, newOfficer, details);
        auditLogService.recordTargetByIds(adminUserId, "CLAIM_REASSIGNED", "CLAIM",
                saved.getPublicId().toString(), details + "; officer=" + newOfficer.getPublicId());
        notificationService.createNotification(newOfficer, claim.getReport(), saved,
                NotificationType.CLAIM_ASSIGNED, "Claim assigned to you",
                "An administrator assigned a claim for '" + claim.getReport().getItemName() + "' to you.");
        if (oldOfficer != null && !oldOfficer.getUserId().equals(newOfficer.getUserId())) {
            notificationService.createNotification(oldOfficer, claim.getReport(), saved,
                    NotificationType.CLAIM_ASSIGNED, "Claim reassigned",
                    "An administrator reassigned a claim to another officer.");
        }
        notificationService.createNotification(claim.getClaimant(), claim.getReport(), saved,
                NotificationType.CLAIM_ASSIGNED, "Claim assignment updated",
                "An officer has been assigned to review your claim.");
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ClaimResponse getClaimByPublicId(UUID claimPublicId, Integer requesterUserId,
                                            boolean officerAccess, boolean adminAccess) {
        Claim claim = findClaim(claimPublicId);
        requireReadAccess(claim, requesterUserId, officerAccess, adminAccess);
        return toResponse(claim);
    }

    @Override
    @Transactional
    public ClaimResponse cancelClaim(UUID claimPublicId, Integer claimantUserId) {
        Claim claim = lockClaimWithReport(claimPublicId);
        if (!claim.getClaimant().getUserId().equals(claimantUserId)) {
            throw notFound("Claim not found");
        }
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unassigned pending claims can be cancelled");
        }
        ClaimStatus previous = claim.getStatus();
        claim.setStatus(ClaimStatus.CANCELLED);
        Claim saved = claimRepository.save(claim);
        recordHistory(saved, claim.getClaimant(), "CLAIM_CANCELLED", previous, ClaimStatus.CANCELLED, null,
                "Claimant cancelled the pending claim");
        auditLogService.recordTargetByIds(claimantUserId, "CLAIM_CANCELLED", "CLAIM",
                saved.getPublicId().toString(), "Claimant cancelled a pending claim");
        notificationService.createNotification(claim.getReport().getUser(), claim.getReport(), saved,
                NotificationType.CLAIM_CANCELLED, "Claim withdrawn",
                "A pending claim for your item '" + claim.getReport().getItemName() + "' was cancelled.");
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getMyClaims(Integer claimantUserId) {
        return claimRepository.findByClaimant_UserIdOrderByCreatedAtDesc(claimantUserId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getClaimsForReport(UUID reportPublicId, Integer requesterUserId, boolean adminAccess) {
        ItemReport report = findReport(reportPublicId);
        return claimRepository.findByReport_ReportIdOrderByCreatedAtDesc(report.getReportId()).stream()
                .filter(claim -> adminAccess || isVisibleToOfficer(claim, requesterUserId))
                .map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getPendingClaims() {
        return claimRepository.findByStatusAndAssignedOfficerIsNullOrderByCreatedAtAsc(ClaimStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getAssignedClaims(Integer officerUserId) {
        return claimRepository.findByAssignedOfficer_UserIdAndStatusInOrderByCreatedAtAsc(
                        officerUserId, ASSIGNED_STATUSES).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getAllClaims() {
        return claimRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getOpenWorklist() {
        return claimRepository.findTop20ByStatusInOrderByCreatedAtAsc(OPEN_STATUSES)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getApprovedClaimsAwaitingCollection() {
        return claimRepository.findByStatusAndReport_StatusOrderByCreatedAtAsc(
                        ClaimStatus.APPROVED, ItemStatus.CLAIMED)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimHistoryResponse> getClaimHistory(UUID claimPublicId, Integer requesterUserId,
                                                       boolean officerAccess, boolean adminAccess) {
        Claim claim = findClaim(claimPublicId);
        requireReadAccess(claim, requesterUserId, officerAccess, adminAccess);
        return claimHistoryRepository.findByClaim_ClaimIdOrderByCreatedAtAsc(claim.getClaimId()).stream()
                .map(event -> new ClaimHistoryResponse(event.getAction(), event.getFromStatus(), event.getToStatus(),
                        event.getActor().getPublicId(), event.getActor().getFullName(),
                        event.getAssignedOfficer() == null ? null : event.getAssignedOfficer().getPublicId(),
                        event.getAssignedOfficer() == null ? null : event.getAssignedOfficer().getFullName(),
                        event.getDetails(), event.getCreatedAt()))
                .toList();
    }

    private void notifyClaimantForDecision(Claim claim, ClaimStatus decision, String note) {
        NotificationType type = decision == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED
                ? NotificationType.ADDITIONAL_INFORMATION_REQUESTED : NotificationType.CLAIM_UPDATE;
        String title = decision == ClaimStatus.APPROVED ? "Claim approved"
                : decision == ClaimStatus.REJECTED ? "Claim rejected" : "More information requested";
        String message = decision == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED
                ? "Please provide more information for your claim: " + note
                : "Your claim for '" + claim.getReport().getItemName() + "' was " + decision.name().toLowerCase() + "."
                    + (note == null ? "" : " " + note);
        notificationService.createNotification(claim.getClaimant(), claim.getReport(), claim, type, title, message);
    }

    private void notifyOfficers(ItemReport report, Claim claim, Integer claimantId, Integer ownerId,
                                NotificationType type, String title, String message) {
        for (User operator : userRoleRepository.findActiveOperators()) {
            if (operator.getUserId().equals(claimantId) || operator.getUserId().equals(ownerId)) continue;
            notificationService.createNotification(operator, report, claim, type, title, message);
        }
    }

    private void requireReadAccess(Claim claim, Integer requesterUserId, boolean officerAccess, boolean adminAccess) {
        if (adminAccess || claim.getClaimant().getUserId().equals(requesterUserId)) return;
        if (officerAccess && isVisibleToOfficer(claim, requesterUserId)) return;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to access this claim");
    }

    private boolean isVisibleToOfficer(Claim claim, Integer officerUserId) {
        return claim.getStatus() == ClaimStatus.PENDING && claim.getAssignedOfficer() == null
                || claim.getAssignedOfficer() != null
                    && claim.getAssignedOfficer().getUserId().equals(officerUserId);
    }

    private void requireAssignedOfficer(Claim claim, Integer officerUserId) {
        if (claim.getAssignedOfficer() == null || !claim.getAssignedOfficer().getUserId().equals(officerUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the officer assigned to this claim can review it");
        }
        requireActiveOfficer(findUser(officerUserId));
    }

    private void requireActiveOfficer(User officer) {
        boolean hasOfficer = userRoleRepository.findWithRoleByUserId(officer.getUserId()).stream()
                .anyMatch(role -> RoleName.OFFICER.name().equals(role.getRole().getRoleName())
                        || RoleName.ADMIN.name().equals(role.getRole().getRoleName()));
        if (officer.getAccountStatus() != AccountStatus.ACTIVE || !hasOfficer) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "An active OFFICER role is required");
        }
    }

    private Claim lockClaimWithReport(UUID claimPublicId) {
        UUID reportPublicId = claimRepository.findReportPublicIdByPublicId(claimPublicId)
                .orElseThrow(() -> notFound("Claim not found"));
        lockReport(reportPublicId);
        return claimRepository.findByPublicIdForUpdate(claimPublicId)
                .orElseThrow(() -> notFound("Claim not found"));
    }

    private ItemReport lockReport(UUID reportPublicId) {
        return reportRepository.findByPublicIdForUpdate(reportPublicId)
                .orElseThrow(() -> notFound("Item report not found"));
    }

    private Claim findClaim(UUID publicId) {
        return claimRepository.findByPublicId(publicId)
                .orElseThrow(() -> notFound("Claim not found"));
    }

    private ItemReport findReport(UUID publicId) {
        return reportRepository.findByPublicIdWithDetails(publicId)
                .orElseThrow(() -> notFound("Item report not found"));
    }

    private User findUser(Integer id) {
        return userRepository.findById(id).orElseThrow(() -> notFound("User not found"));
    }

    private void recordHistory(Claim claim, User actor, String action, ClaimStatus from, ClaimStatus to,
                               User assignedOfficer, String details) {
        ClaimHistory entry = new ClaimHistory();
        entry.setClaim(claim);
        entry.setActor(actor);
        entry.setAction(action);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setAssignedOfficer(assignedOfficer);
        entry.setDetails(details == null ? null : details.trim());
        claimHistoryRepository.save(entry);
    }

    private String actionFor(ClaimStatus decision) {
        return switch (decision) {
            case APPROVED -> "CLAIM_APPROVED";
            case REJECTED -> "CLAIM_REJECTED";
            case ADDITIONAL_INFORMATION_REQUIRED -> "ADDITIONAL_INFORMATION_REQUESTED";
            default -> throw new BadRequestException("Unsupported claim decision");
        };
    }

    private ClaimResponse toResponse(Claim claim) {
        User assigned = claim.getAssignedOfficer();
        return new ClaimResponse(claim.getPublicId(), claim.getReport().getPublicId(),
                claim.getReport().getReportId(), claim.getReport().getItemName(),
                claim.getClaimant().getPublicId(), claim.getClaimant().getFullName(),
                claim.getClaimant().getEmail(), claim.getClaimant().getUserType() == null
                        ? null : claim.getClaimant().getUserType().name(),
                claim.getVerificationAnswer(), claim.getStatus(),
                claim.getReviewedBy() == null ? null : claim.getReviewedBy().getPublicId(),
                claim.getReviewNote(), assigned == null ? null : assigned.getPublicId(),
                assigned == null ? null : assigned.getFullName(), claim.getAssignedAt(),
                claim.getCreatedAt(), claim.getReviewedAt());
    }

    private User findUserByPublicId(UUID publicId) {
        return userRepository.findByPublicId(publicId).orElseThrow(() -> notFound("Officer account not found"));
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}

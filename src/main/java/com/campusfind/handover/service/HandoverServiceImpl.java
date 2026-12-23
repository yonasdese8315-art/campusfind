package com.campusfind.handover.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.claim.entity.Claim;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.dto.HandoverResponse;
import com.campusfind.handover.entity.HandoverType;
import com.campusfind.handover.entity.ItemHandover;
import com.campusfind.handover.repository.ItemHandoverRepository;
import com.campusfind.location.entity.Location;
import com.campusfind.location.repository.LocationRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.history.service.ItemStatusHistoryService;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.service.NotificationService;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/** Records receipt and release of items, including the returned status transition. */
@Service
public class HandoverServiceImpl implements HandoverService {
    private final ItemHandoverRepository handoverRepository;
    private final ClaimRepository claimRepository;
    private final UserRepository userRepository;
    private final ItemReportRepository reportRepository;
    private final ItemStatusHistoryService historyService;
    private final NotificationService notificationService;
    private final LocationRepository locationRepository;
    private final AuditLogService auditLogService;

    public HandoverServiceImpl(ItemHandoverRepository handoverRepository,
                               ClaimRepository claimRepository,
                               UserRepository userRepository,
                               ItemReportRepository reportRepository,
                               ItemStatusHistoryService historyService,
                               NotificationService notificationService,
                               LocationRepository locationRepository,
                               AuditLogService auditLogService) {
        this.handoverRepository = handoverRepository;
        this.claimRepository = claimRepository;
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
        this.historyService = historyService;
        this.notificationService = notificationService;
        this.locationRepository = locationRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional
    public HandoverResponse recordHandover(HandoverRequest request, Integer officerUserId) {
        ItemReport report = reportRepository.findByPublicIdForUpdate(request.reportPublicId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item report not found"));
        Location location = locationRepository.findById(request.officeId()).filter(Location::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active location not found"));
        User officer = userRepository.findById(officerUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Officer not found"));

        Claim claim = null;
        if (request.handoverType() == HandoverType.RECEIVED) {
            if (request.claimPublicId() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RECEIVED handover must not reference a claim");
            }
            if (report.getReportType() != com.campusfind.item.entity.ReportType.FOUND
                    || report.getReviewStatus() != ReportReviewStatus.APPROVED
                    || report.getCustodyStatus() != CustodyStatus.WITH_FINDER
                    || report.getStatus() != ItemStatus.FOUND) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Only an approved found report with the item still with its finder can be received");
            }
        } else if (request.handoverType() == HandoverType.RELEASED) {
            if (request.claimPublicId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "RELEASED handover requires an approved claim");
            }
            if (!request.identityVerified()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claimant identity must be verified before release");
            }
            claim = claimRepository.findByPublicId(request.claimPublicId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Claim not found"));
            if (claim.getStatus() != ClaimStatus.APPROVED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an approved claim can be released");
            }
            if (!claim.getReport().getPublicId().equals(request.reportPublicId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Claim does not belong to this report");
            }
            if (handoverRepository.existsByClaim_ClaimIdAndHandoverType(claim.getClaimId(), HandoverType.RELEASED)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This claim has already been released");
            }
            if (report.getStatus() != ItemStatus.CLAIMED
                    || report.getCustodyStatus() != CustodyStatus.RECEIVED_IN_OFFICE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an approved claim for an in-office item can be released");
            }
            if (!handoverRepository.existsByReport_ReportIdAndHandoverType(report.getReportId(), HandoverType.RECEIVED)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The item must be received by the office before release");
            }
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported handover type");
        }

        ItemHandover handover = new ItemHandover();
        handover.setReport(report);
        handover.setLocation(location);
        handover.setClaim(claim);
        handover.setOfficer(officer);
        handover.setHandoverType(request.handoverType());
        handover.setGiverName(request.giverName().trim());
        handover.setRecipientName(request.recipientName().trim());
        handover.setIdentityVerified(request.identityVerified());
        handover.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        ItemHandover saved = handoverRepository.save(handover);
        if (request.handoverType() == HandoverType.RELEASED) {
            ItemStatus previous = report.getStatus();
            report.setStatus(ItemStatus.RETURNED);
            report.setCustodyStatus(CustodyStatus.RELEASED);
            reportRepository.save(report);
            historyService.record(report, officer, previous, ItemStatus.RETURNED, "Physical handover completed");
            notificationService.createNotification(claim.getClaimant(), report, claim,
                    NotificationType.HANDOVER_COMPLETE, "Item returned",
                    "The item '" + report.getItemName() + "' has been released to you.");
            if (!report.getUser().getUserId().equals(claim.getClaimant().getUserId())) {
                notificationService.createNotification(report.getUser(), report, claim,
                        NotificationType.HANDOVER_COMPLETE, "Item handover completed",
                        "The item '" + report.getItemName() + "' was released to the approved claimant.");
            }
        } else {
            ItemStatus previous = report.getStatus();
            report.setStatus(ItemStatus.IN_OFFICE);
            report.setCustodyStatus(CustodyStatus.RECEIVED_IN_OFFICE);
            reportRepository.save(report);
            historyService.record(report, officer, previous, ItemStatus.IN_OFFICE,
                    "Found item received by the office");
            notificationService.createNotification(report.getUser(), report, null,
                    NotificationType.HANDOVER_COMPLETE, "Found item received by the office",
                    "Your found item '" + report.getItemName() + "' was received at " + location.getFormattedName() + ".");
        }
        if (request.handoverType() == HandoverType.RELEASED) {
            auditLogService.recordTargetByIds(officerUserId, "CLAIMANT_IDENTITY_VERIFIED", "CLAIM",
                    claim.getPublicId().toString(), "Identity verification passed before physical release");
        }
        String auditDetails = "Recorded " + request.handoverType().name() + " for report " + report.getPublicId()
                + " at " + location.getFormattedName()
                + (request.handoverType() == HandoverType.RELEASED ? "; claimant identity verified" : "");
        auditLogService.recordTargetByIds(officerUserId, "ITEM_HANDOVER_" + request.handoverType().name(),
                "ITEM_HANDOVER", saved.getPublicId().toString(), auditDetails);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getHandoversForReport(UUID reportPublicId, Integer requesterUserId) {
        ItemReport report = reportRepository.findByPublicId(reportPublicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item report not found"));
        Integer reportId = report.getReportId();
        return handoverRepository.findByReport_ReportIdOrderByHandoverDateDesc(reportId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getMyHandovers(Integer officerUserId) {
        return handoverRepository.findByOfficer_UserIdOrderByHandoverDateDesc(officerUserId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getAllHandovers() {
        return handoverRepository.findAllByOrderByHandoverDateDesc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getRecentHandoversForOfficer(Integer officerUserId) {
        return handoverRepository.findTop10ByOfficer_UserIdOrderByHandoverDateDesc(officerUserId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HandoverResponse> getRecentHandovers() {
        return handoverRepository.findTop20ByOrderByHandoverDateDesc().stream().map(this::toResponse).toList();
    }

    private HandoverResponse toResponse(ItemHandover h) {
        ItemReport report = h.getReport();
        Location location = h.getLocation();
        Claim claim = h.getClaim();
        return new HandoverResponse(h.getPublicId(), report.getPublicId(), report.getItemName(),
                claim == null ? null : claim.getPublicId(),
                claim == null ? null : claim.getClaimant().getFullName(),
                claim == null ? null : claim.getClaimant().getEmail(),
                claim == null || claim.getAssignedOfficer() == null ? null : claim.getAssignedOfficer().getFullName(),
                h.getOfficer().getPublicId(), h.getOfficer().getFullName(),
                location == null ? null : location.getLocationId(), location == null ? null : location.getFormattedName(),
                h.getHandoverType(), h.getGiverName(), h.getRecipientName(), h.isIdentityVerified(),
                h.getHandoverDate(), h.getNotes());
    }
}

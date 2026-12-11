package com.campusfind.claim.service;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.claim.entity.Claim;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.user.entity.User;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReviewStatus;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.user.repository.UserRepository;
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
    private static final List<ClaimStatus> ACTIVE_STATUSES = List.of(ClaimStatus.PENDING, ClaimStatus.APPROVED);

    private final ClaimRepository claimRepository;
    private final ItemReportRepository reportRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public ClaimServiceImpl(ClaimRepository claimRepository, ItemReportRepository reportRepository,
                            UserRepository userRepository, NotificationService notificationService) {
        this.claimRepository = claimRepository;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public ClaimResponse submitClaim(UUID reportPublicId, Integer claimantUserId, ClaimRequest request) {
        ItemReport report = reportRepository.findAll().stream()
                .filter(item -> reportPublicId.equals(item.getPublicId()))
                .findFirst().orElseThrow(() -> notFound("Item report not found"));
        if (report.getReportType() != ReportType.FOUND || report.getReviewStatus() != ReviewStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Claims can only be submitted for approved FOUND reports");
        }
        User claimant = findUser(claimantUserId);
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
        return toResponse(claimRepository.save(claim));
    }

    @Override
    @Transactional
    public ClaimResponse reviewClaim(UUID claimPublicId, Integer reviewerUserId, ClaimReviewRequest request) {
        Claim claim = findClaim(claimPublicId);
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending claims can be reviewed");
        }
        if (request.decision() != ClaimStatus.APPROVED && request.decision() != ClaimStatus.REJECTED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision must be APPROVED or REJECTED");
        }
        if (request.decision() == ClaimStatus.APPROVED
                && claimRepository.existsByReport_ReportIdAndStatus(claim.getReport().getReportId(), ClaimStatus.APPROVED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another claim has already been approved for this report");
        }
        User reviewer = findUser(reviewerUserId);
        claim.setStatus(request.decision());
        claim.setReviewedBy(reviewer);
        claim.setReviewNote(blankToNull(request.reviewNote()));
        claim.setReviewedAt(LocalDateTime.now(ZoneOffset.UTC));
        Claim saved = claimRepository.save(claim);

        String decision = request.decision() == ClaimStatus.APPROVED ? "approved" : "rejected";
        notificationService.createNotification(claim.getClaimant(), claim.getReport(), saved,
                NotificationType.CLAIM_UPDATE, "Claim " + decision,
                "Your claim for '" + claim.getReport().getItemName() + "' has been " + decision + ".");
        return toResponse(saved);
    }

    @Override
    @Transactional
    public ClaimResponse cancelClaim(UUID claimPublicId, Integer claimantUserId) {
        Claim claim = claimRepository.findByPublicIdAndClaimant_UserId(claimPublicId, claimantUserId)
                .orElseThrow(() -> notFound("Claim not found"));
        if (claim.getStatus() != ClaimStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending claims can be cancelled");
        }
        claim.setStatus(ClaimStatus.CANCELLED);
        return toResponse(claimRepository.save(claim));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getMyClaims(Integer claimantUserId) {
        return claimRepository.findByClaimant_UserIdOrderByCreatedAtDesc(claimantUserId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClaimResponse> getClaimsForReport(UUID reportPublicId) {
        ItemReport report = findReport(reportPublicId);
        return claimRepository.findByReport_ReportIdOrderByCreatedAtDesc(report.getReportId())
                .stream().map(this::toResponse).toList();
    }

    private Claim findClaim(UUID publicId) {
        return claimRepository.findByPublicId(publicId)
                .orElseThrow(() -> notFound("Claim not found"));
    }

    private ItemReport findReport(UUID publicId) {
        return reportRepository.findAll().stream().filter(r -> publicId.equals(r.getPublicId()))
                .findFirst().orElseThrow(() -> notFound("Item report not found"));
    }

    private User findUser(Integer id) {
        return userRepository.findById(id).orElseThrow(() -> notFound("User not found"));
    }

    private ClaimResponse toResponse(Claim claim) {
        return new ClaimResponse(claim.getPublicId(), claim.getReport().getPublicId(),
                claim.getClaimant().getPublicId(), claim.getClaimant().getFullName(),
                claim.getVerificationAnswer(), claim.getStatus(),
                claim.getReviewedBy() == null ? null : claim.getReviewedBy().getPublicId(),
                claim.getReviewNote(), claim.getCreatedAt(), claim.getReviewedAt());
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

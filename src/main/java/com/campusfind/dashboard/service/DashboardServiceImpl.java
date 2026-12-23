package com.campusfind.dashboard.service;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.audit.service.AuditLogService;
import com.campusfind.claim.dto.ClaimHistoryResponse;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.claim.entity.ClaimHistory;
import com.campusfind.claim.entity.ClaimStatus;
import com.campusfind.claim.repository.ClaimHistoryRepository;
import com.campusfind.claim.repository.ClaimRepository;
import com.campusfind.claim.service.ClaimService;
import com.campusfind.dashboard.dto.*;
import com.campusfind.handover.entity.HandoverType;
import com.campusfind.handover.service.HandoverService;
import com.campusfind.history.entity.ItemStatusHistory;
import com.campusfind.history.repository.ItemStatusHistoryRepository;
import com.campusfind.image.service.ItemImageServiceImpl;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.item.service.ItemService;
import com.campusfind.notification.repository.NotificationRepository;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.repository.UserRoleRepository;
import com.campusfind.claim.repository.ClaimEvidenceRepository;
import com.campusfind.handover.repository.ItemHandoverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class DashboardServiceImpl implements DashboardService {
    private static final List<ClaimStatus> OPEN_CLAIM_STATUSES = List.of(
            ClaimStatus.PENDING, ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW,
            ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);
    private static final List<ClaimStatus> ASSIGNED_CLAIM_STATUSES = List.of(
            ClaimStatus.ASSIGNED, ClaimStatus.UNDER_REVIEW, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED);

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final ItemReportRepository itemReportRepository;
    private final ClaimRepository claimRepository;
    private final ClaimHistoryRepository claimHistoryRepository;
    private final ItemStatusHistoryRepository itemStatusHistoryRepository;
    private final NotificationRepository notificationRepository;
    private final ItemHandoverRepository itemHandoverRepository;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final HandoverService handoverService;
    private final AuditLogService auditLogService;

    public DashboardServiceImpl(UserRepository userRepository, UserRoleRepository userRoleRepository,
                                ItemReportRepository itemReportRepository, ClaimRepository claimRepository,
                                ClaimHistoryRepository claimHistoryRepository,
                                ItemStatusHistoryRepository itemStatusHistoryRepository,
                                NotificationRepository notificationRepository,
                                ItemHandoverRepository itemHandoverRepository,
                                ItemService itemService, ClaimService claimService,
                                HandoverService handoverService, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.itemReportRepository = itemReportRepository;
        this.claimRepository = claimRepository;
        this.claimHistoryRepository = claimHistoryRepository;
        this.itemStatusHistoryRepository = itemStatusHistoryRepository;
        this.notificationRepository = notificationRepository;
        this.itemHandoverRepository = itemHandoverRepository;
        this.itemService = itemService;
        this.claimService = claimService;
        this.handoverService = handoverService;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.countByAccountStatus(AccountStatus.ACTIVE);
        long lockedUsers = userRepository.countByAccountStatus(AccountStatus.SUSPENDED);
        long inactiveUsers = userRepository.countByAccountStatus(AccountStatus.INACTIVE);
        long totalOfficers = userRoleRepository.findAllOfficers().size();
        long foundAwaitingReview = itemReportRepository.countByReportTypeAndReviewStatus(
                ReportType.FOUND, ReportReviewStatus.PENDING_REVIEW);
        long awaitingReceipt = itemReportRepository.countByReportTypeAndReviewStatusAndCustodyStatus(
                ReportType.FOUND, ReportReviewStatus.APPROVED, CustodyStatus.WITH_FINDER);
        long inOffice = itemReportRepository.countByReportTypeAndCustodyStatus(
                ReportType.FOUND, CustodyStatus.RECEIVED_IN_OFFICE);
        AdminDashboardResponse.Overview overview = new AdminDashboardResponse.Overview(
                totalUsers, activeUsers, lockedUsers, inactiveUsers, totalOfficers,
                itemReportRepository.count(), itemReportRepository.countByReportType(ReportType.LOST),
                itemReportRepository.countByReportType(ReportType.FOUND), foundAwaitingReview, awaitingReceipt,
                inOffice, claimRepository.countByStatus(ClaimStatus.PENDING),
                claimRepository.countByStatus(ClaimStatus.ASSIGNED),
                claimRepository.countByStatus(ClaimStatus.UNDER_REVIEW),
                claimRepository.countByStatus(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED),
                claimRepository.countByStatus(ClaimStatus.APPROVED),
                claimRepository.countByStatus(ClaimStatus.REJECTED),
                itemHandoverRepository.countByHandoverType(HandoverType.RELEASED));

        List<AdminDashboardResponse.OfficerWorkload> officers = userRoleRepository.findAllOfficers().stream()
                .map(this::toWorkload).toList();
        List<ClaimResponse> openWork = claimService.getOpenWorklist();
        return new AdminDashboardResponse(overview, officers,
                itemService.getFoundReportsPendingReview().stream().limit(20).toList(),
                itemService.getFoundReportsAwaitingReceipt().stream().limit(20).toList(),
                claimService.getPendingClaims().stream().limit(20).toList(),
                openWork.stream().filter(c -> c.assignedOfficerPublicId() != null).limit(20).toList(),
                handoverService.getRecentHandovers(), auditLogService.getRecentAuditLogs());
    }

    @Override
    @Transactional(readOnly = true)
    public OfficerDashboardResponse getOfficerDashboard(Integer officerUserId) {
        List<ItemResponse> reviewQueue = itemService.getFoundReportsPendingReview();
        List<ItemResponse> receiptQueue = itemService.getFoundReportsAwaitingReceipt();
        List<ClaimResponse> unassigned = claimService.getPendingClaims();
        List<ClaimResponse> assigned = claimService.getAssignedClaims(officerUserId);
        List<ClaimResponse> additionalInfo = assigned.stream()
                .filter(c -> c.status() == ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED).toList();
        List<ClaimResponse> approved = claimService.getApprovedClaimsAwaitingCollection();
        return new OfficerDashboardResponse(reviewQueue.size(), receiptQueue.size(),
                itemReportRepository.countByReportTypeAndCustodyStatus(
                        ReportType.FOUND, CustodyStatus.RECEIVED_IN_OFFICE),
                unassigned.size(), assigned.size(), additionalInfo.size(), approved.size(),
                reviewQueue, receiptQueue, unassigned, assigned, additionalInfo, approved,
                handoverService.getRecentHandoversForOfficer(officerUserId));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDashboardResponse getUserDashboard(Integer userId) {
        return new UserDashboardResponse(
                itemReportRepository.countByUser_UserIdAndReportType(userId, ReportType.LOST),
                itemReportRepository.countByUser_UserIdAndReportType(userId, ReportType.FOUND),
                claimRepository.countByClaimant_UserIdAndStatusIn(userId, OPEN_CLAIM_STATUSES),
                claimRepository.countByClaimant_UserIdAndStatus(userId, ClaimStatus.APPROVED),
                claimRepository.countByClaimant_UserIdAndStatus(userId, ClaimStatus.REJECTED),
                claimRepository.countByClaimant_UserIdAndStatus(
                        userId, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED),
                notificationRepository.countByUser_UserIdAndReadFalse(userId), getMyHistory(userId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserHistoryResponse> getMyHistory(Integer userId) {
        List<UserHistoryResponse> history = new ArrayList<>();
        for (ItemStatusHistory event : itemStatusHistoryRepository
                .findTop50ByReport_User_UserIdOrderByChangedAtDesc(userId)) {
            history.add(new UserHistoryResponse("ITEM", event.getReport().getPublicId(), null,
                    event.getReport().getItemName(),
                    (event.getOldStatus() == null ? "" : event.getOldStatus() + " → ") + event.getNewStatus(),
                    event.getChangeReason(), event.getChangedAt()));
        }
        for (ClaimHistory event : claimHistoryRepository.findTop50ByClaim_Claimant_UserIdOrderByCreatedAtDesc(userId)) {
            history.add(new UserHistoryResponse("CLAIM", event.getClaim().getReport().getPublicId(),
                    event.getClaim().getPublicId(), event.getClaim().getReport().getItemName(), event.getAction(),
                    event.getDetails(), event.getCreatedAt()));
        }
        return history.stream().sorted(Comparator.comparing(UserHistoryResponse::createdAt).reversed())
                .limit(50).toList();
    }

    private AdminDashboardResponse.OfficerWorkload toWorkload(User officer) {
        return new AdminDashboardResponse.OfficerWorkload(officer.getPublicId(), officer.getFullName(),
                officer.getAccountStatus(), claimRepository.countByReviewedBy_UserId(officer.getUserId()),
                itemHandoverRepository.countByOfficer_UserIdAndHandoverType(
                        officer.getUserId(), HandoverType.RECEIVED),
                itemHandoverRepository.countByOfficer_UserIdAndHandoverType(
                        officer.getUserId(), HandoverType.RELEASED),
                claimRepository.countByAssignedOfficer_UserIdAndStatusIn(officer.getUserId(), ASSIGNED_CLAIM_STATUSES));
    }
}

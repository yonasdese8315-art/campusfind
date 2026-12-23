package com.campusfind.dashboard.dto;

import com.campusfind.audit.dto.AuditLogResponse;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.handover.dto.HandoverResponse;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.user.entity.AccountStatus;

import java.util.List;
import java.util.UUID;

public record AdminDashboardResponse(
        Overview overview,
        List<OfficerWorkload> officers,
        List<ItemResponse> foundReportsAwaitingReview,
        List<ItemResponse> foundReportsAwaitingReceipt,
        List<ClaimResponse> claimsAwaitingAssignment,
        List<ClaimResponse> assignedClaims,
        List<HandoverResponse> recentHandovers,
        List<AuditLogResponse> recentActivities
) {
    public record Overview(
            long totalUsers,
            long activeUsers,
            long lockedUsers,
            long inactiveUsers,
            long totalOfficers,
            long totalItemReports,
            long lostReports,
            long foundReports,
            long foundReportsAwaitingReview,
            long itemsAwaitingOfficeReceipt,
            long itemsInOffice,
            long pendingClaims,
            long assignedClaims,
            long claimsUnderReview,
            long claimsAwaitingAdditionalInformation,
            long approvedClaims,
            long rejectedClaims,
            long completedHandovers
    ) { }

    public record OfficerWorkload(
            UUID officerPublicId,
            String officerName,
            AccountStatus accountStatus,
            long claimsReviewed,
            long itemsReceived,
            long handoversCompleted,
            long outstandingAssignedClaims
    ) { }
}

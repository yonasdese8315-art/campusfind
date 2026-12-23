package com.campusfind.dashboard.dto;

import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.handover.dto.HandoverResponse;
import com.campusfind.item.dto.ItemResponse;
import java.util.List;

public record OfficerDashboardResponse(
        long foundReportsAwaitingReview,
        long foundReportsAwaitingReceipt,
        long itemsInOffice,
        long unassignedPendingClaims,
        long myAssignedClaims,
        long claimsAwaitingAdditionalInformation,
        long approvedClaimsAwaitingCollectionCount,
        List<ItemResponse> reviewQueue,
        List<ItemResponse> receiptQueue,
        List<ClaimResponse> unassignedClaims,
        List<ClaimResponse> assignedClaims,
        List<ClaimResponse> additionalInformationClaims,
        List<ClaimResponse> approvedClaimsAwaitingCollection,
        List<HandoverResponse> recentHandovers
) { }

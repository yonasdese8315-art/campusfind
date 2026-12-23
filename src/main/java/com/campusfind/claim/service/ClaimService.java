package com.campusfind.claim.service;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.claim.dto.ClaimHistoryResponse;

import java.util.List;
import java.util.UUID;

public interface ClaimService {
    ClaimResponse submitClaim(UUID reportPublicId, Integer claimantUserId, ClaimRequest request);
    ClaimResponse reviewClaim(UUID claimPublicId, Integer reviewerUserId, ClaimReviewRequest request);
    ClaimResponse getClaimByPublicId(UUID claimPublicId, Integer requesterUserId, boolean officerAccess, boolean adminAccess);
    ClaimResponse cancelClaim(UUID claimPublicId, Integer claimantUserId);
    List<ClaimResponse> getMyClaims(Integer claimantUserId);
    List<ClaimResponse> getClaimsForReport(UUID reportPublicId, Integer requesterUserId, boolean adminAccess);
    List<ClaimResponse> getPendingClaims();
    ClaimResponse takeResponsibility(UUID claimPublicId, Integer officerUserId);
    ClaimResponse startReview(UUID claimPublicId, Integer officerUserId);
    ClaimResponse requestAdditionalInformation(UUID claimPublicId, Integer officerUserId, ClaimReviewRequest request);
    ClaimResponse respondToAdditionalInformation(UUID claimPublicId, Integer claimantUserId, String message);
    ClaimResponse reassign(UUID claimPublicId, UUID officerPublicId, Integer adminUserId, String reason);
    List<ClaimResponse> getAssignedClaims(Integer officerUserId);
    List<ClaimResponse> getAllClaims();
    List<ClaimResponse> getOpenWorklist();
    List<ClaimResponse> getApprovedClaimsAwaitingCollection();
    List<ClaimHistoryResponse> getClaimHistory(UUID claimPublicId, Integer requesterUserId,
                                               boolean officerAccess, boolean adminAccess);
}

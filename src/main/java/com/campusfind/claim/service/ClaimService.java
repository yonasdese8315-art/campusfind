package com.campusfind.claim.service;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.dto.ClaimResponse;

import java.util.List;
import java.util.UUID;

public interface ClaimService {
    ClaimResponse submitClaim(UUID reportPublicId, Integer claimantUserId, ClaimRequest request);
    ClaimResponse reviewClaim(UUID claimPublicId, Integer reviewerUserId, ClaimReviewRequest request);
    ClaimResponse cancelClaim(UUID claimPublicId, Integer claimantUserId);
    List<ClaimResponse> getMyClaims(Integer claimantUserId);
    List<ClaimResponse> getClaimsForReport(UUID reportPublicId);
}

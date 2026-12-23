package com.campusfind.claim.controller;

import com.campusfind.claim.dto.ClaimReassignmentRequest;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.claim.service.ClaimService;
import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/claims")
@PreAuthorize("hasRole('ADMIN')")
public class AdminClaimController {
    private final ClaimService claimService;

    public AdminClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public ApiResponse<List<ClaimResponse>> getAllClaims() {
        return ApiResponse.ok("Claims retrieved", claimService.getAllClaims());
    }

    @PutMapping("/{claimPublicId}/assignment")
    public ApiResponse<ClaimResponse> reassignClaim(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails actor,
            @Valid @RequestBody ClaimReassignmentRequest request) {
        return ApiResponse.ok("Claim reassigned", claimService.reassign(
                claimPublicId, request.officerPublicId(), actor.getUserId(), request.reason()));
    }
}

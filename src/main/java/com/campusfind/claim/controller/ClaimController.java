package com.campusfind.claim.controller;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.claim.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** REST endpoints for claimant and officer claim workflows. */
@RestController
@RequestMapping("/api/claims")
public class ClaimController {
    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /** Submit a claim for an approved FOUND report. */
    @PostMapping("/reports/{reportPublicId}")
    @PreAuthorize("hasRole('USER')")
    public ClaimResponse submitClaim(
            @PathVariable UUID reportPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ClaimRequest request) {
        return claimService.submitClaim(reportPublicId, userDetails.getUser().getUserId(), request);
    }

    /** Return claims belonging to the currently authenticated claimant. */
    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public List<ClaimResponse> getMyClaims(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return claimService.getMyClaims(userDetails.getUser().getUserId());
    }

    /** Officers and administrators can inspect claims submitted for one report. */
    @GetMapping("/reports/{reportPublicId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public List<ClaimResponse> getClaimsForReport(@PathVariable UUID reportPublicId) {
        return claimService.getClaimsForReport(reportPublicId);
    }

    /** Officers and administrators decide a pending claim. */
    @PatchMapping("/{claimPublicId}/review")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ClaimResponse reviewClaim(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ClaimReviewRequest request) {
        return claimService.reviewClaim(claimPublicId, userDetails.getUser().getUserId(), request);
    }

    /** A claimant can cancel only their own pending claim. */
    @PatchMapping("/{claimPublicId}/cancel")
    @PreAuthorize("hasRole('USER')")
    public ClaimResponse cancelClaim(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return claimService.cancelClaim(claimPublicId, userDetails.getUser().getUserId());
    }
}

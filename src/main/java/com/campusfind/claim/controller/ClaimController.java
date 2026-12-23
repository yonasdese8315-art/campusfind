package com.campusfind.claim.controller;

import com.campusfind.claim.dto.ClaimRequest;
import com.campusfind.claim.dto.ClaimReviewRequest;
import com.campusfind.claim.dto.ClaimResponse;
import com.campusfind.claim.dto.AdditionalInformationResponseRequest;
import com.campusfind.claim.dto.ClaimHistoryResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.claim.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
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
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class ClaimController {
    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    /** Submit a claim for an approved FOUND report. */
    @PostMapping("/reports/{reportPublicId}")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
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

    @GetMapping("/{claimPublicId}")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ClaimResponse getClaimById(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean officerAccess = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER"));
        boolean adminAccess = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).anyMatch(role -> role.equals("ROLE_ADMIN"));
        return claimService.getClaimByPublicId(claimPublicId, userDetails.getUserId(), officerAccess, adminAccess);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('OFFICER')")
    public List<ClaimResponse> getPendingClaims() {
        return claimService.getPendingClaims();
    }

    @GetMapping("/assigned")
    @PreAuthorize("hasRole('OFFICER')")
    public List<ClaimResponse> getAssignedClaims(@AuthenticationPrincipal CustomUserDetails officer) {
        return claimService.getAssignedClaims(officer.getUserId());
    }

    @GetMapping("/approved-awaiting-collection")
    @PreAuthorize("hasRole('OFFICER')")
    public List<ClaimResponse> getApprovedClaimsAwaitingCollection() {
        return claimService.getApprovedClaimsAwaitingCollection();
    }

    /** Officers and administrators can inspect claims submitted for one report. */
    @GetMapping("/reports/{reportPublicId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public List<ClaimResponse> getClaimsForReport(@PathVariable UUID reportPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean isAdmin = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));
        return claimService.getClaimsForReport(reportPublicId, userDetails.getUserId(), isAdmin);
    }

    /** Officers and administrators decide a pending claim. */
    @PatchMapping("/{claimPublicId}/review")
    @PreAuthorize("hasRole('OFFICER')")
    public ClaimResponse reviewClaim(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ClaimReviewRequest request) {
        return claimService.reviewClaim(claimPublicId, userDetails.getUser().getUserId(), request);
    }

    @PostMapping("/{claimPublicId}/take-responsibility")
    @PreAuthorize("hasRole('OFFICER')")
    public ClaimResponse takeResponsibility(@PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return claimService.takeResponsibility(claimPublicId, userDetails.getUserId());
    }

    @PatchMapping("/{claimPublicId}/start-review")
    @PreAuthorize("hasRole('OFFICER')")
    public ClaimResponse startReview(@PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return claimService.startReview(claimPublicId, userDetails.getUserId());
    }

    @PostMapping("/{claimPublicId}/additional-information")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ClaimResponse respondToAdditionalInformation(@PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AdditionalInformationResponseRequest request) {
        return claimService.respondToAdditionalInformation(claimPublicId, userDetails.getUserId(), request.message());
    }

    @GetMapping("/{claimPublicId}/history")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public List<ClaimHistoryResponse> getClaimHistory(@PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean officer = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER"));
        boolean admin = userDetails.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ADMIN"));
        return claimService.getClaimHistory(claimPublicId, userDetails.getUserId(), officer, admin);
    }

    /** A claimant can cancel only their own pending claim. */
    @PatchMapping("/{claimPublicId}/cancel")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ClaimResponse cancelClaim(
            @PathVariable UUID claimPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return claimService.cancelClaim(claimPublicId, userDetails.getUser().getUserId());
    }
}

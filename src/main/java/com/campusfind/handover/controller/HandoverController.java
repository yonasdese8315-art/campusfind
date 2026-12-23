package com.campusfind.handover.controller;

import com.campusfind.handover.dto.HandoverRequest;
import com.campusfind.handover.dto.HandoverResponse;
import com.campusfind.handover.service.HandoverService;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import com.campusfind.common.response.ApiResponse;

@RestController
@RequestMapping("/api/handovers")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class HandoverController {
    private final HandoverService handoverService;

    public HandoverController(HandoverService handoverService) {
        this.handoverService = handoverService;
    }

    @PostMapping
    @PreAuthorize("hasRole('OFFICER')")
    public HandoverResponse recordHandover(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody HandoverRequest request) {
        return handoverService.recordHandover(request, userDetails.getUser().getUserId());
    }

    @GetMapping("/reports/{reportPublicId}")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public List<HandoverResponse> getForReport(
            @PathVariable UUID reportPublicId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return handoverService.getHandoversForReport(reportPublicId, userDetails.getUser().getUserId());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('OFFICER')")
    public List<HandoverResponse> getMyHandovers(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return handoverService.getMyHandovers(userDetails.getUser().getUserId());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<HandoverResponse>> getAllHandovers() {
        return ApiResponse.ok("All handovers retrieved", handoverService.getAllHandovers());
    }
}

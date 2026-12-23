package com.campusfind.support.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.EndpointRateLimiter;
import com.campusfind.support.dto.CreateSupportMessageRequest;
import com.campusfind.support.dto.SupportMessageResponse;
import com.campusfind.support.dto.UpdateSupportMessageStatusRequest;
import com.campusfind.support.service.SupportMessageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/support-messages")
public class SupportMessageController {
    private static final int SUBMIT_MAX_PER_HOUR = 10;

    private final SupportMessageService supportMessageService;
    private final EndpointRateLimiter rateLimiter;

    public SupportMessageController(
            SupportMessageService supportMessageService,
            EndpointRateLimiter rateLimiter) {
        this.supportMessageService = supportMessageService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> submit(
            @Valid @RequestBody CreateSupportMessageRequest request,
            HttpServletRequest httpRequest) {
        String remoteAddress = httpRequest == null ? "unknown" : httpRequest.getRemoteAddr();
        if (!rateLimiter.allow("support-submit", remoteAddress, SUBMIT_MAX_PER_HOUR, Duration.ofHours(1).toMillis())) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many support messages submitted recently. Please wait before sending another.");
        }
        supportMessageService.submit(request, remoteAddress);
        return ApiResponse.ok("Message received. Staff can reply using the email you provided.", null);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public ApiResponse<List<SupportMessageResponse>> getInbox() {
        return ApiResponse.ok("Support messages retrieved", supportMessageService.getInbox());
    }

    @PatchMapping("/{publicId}/status")
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public ApiResponse<SupportMessageResponse> updateStatus(
            @PathVariable UUID publicId,
            @Valid @RequestBody UpdateSupportMessageStatusRequest request,
            @AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.ok("Support message status updated",
                supportMessageService.updateStatus(publicId, request, actor.getUserId()));
    }
}

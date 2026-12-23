package com.campusfind.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.dto.request.ForgotPasswordRequest;
import com.campusfind.dto.request.RequestOTPRequest;
import com.campusfind.dto.request.ResetPasswordRequest;
import com.campusfind.dto.request.VerifyOTPRequest;
import com.campusfind.dto.response.OTPResponse;
import com.campusfind.dto.response.PasswordResetRequestResponse;
import com.campusfind.dto.response.VerifyOTPResponse;
import com.campusfind.service.PasswordResetOTPService;
import com.campusfind.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
public class PasswordResetController {
    private static final String REQUEST_MESSAGE =
            "If an account exists with this email, a password reset link has been sent.";
    private static final String LOCAL_DEV_MESSAGE =
            "A one-time local development reset link is ready. It expires after 15 minutes.";
    private static final String OTP_MESSAGE =
            "If an account exists with this email, an OTP code has been sent.";

    private final PasswordResetService passwordResetService;
    private final PasswordResetOTPService otpService;
    private final boolean localDevLinkEnabled;

    public PasswordResetController(
            PasswordResetService passwordResetService,
            PasswordResetOTPService otpService,
            @Value("${app.password-reset.dev-link-enabled:false}") boolean localDevLinkEnabled) {
        this.passwordResetService = passwordResetService;
        this.otpService = otpService;
        this.localDevLinkEnabled = localDevLinkEnabled;
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<PasswordResetRequestResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {
        String remoteAddress = httpRequest.getRemoteAddr();
        boolean includeLocalDevLink = localDevLinkEnabled && isLoopback(remoteAddress);
        String devResetLink = passwordResetService.requestPasswordReset(
                request.getEmail(), remoteAddress, includeLocalDevLink);
        var data = devResetLink == null ? null : new PasswordResetRequestResponse(devResetLink);
        String message = devResetLink == null ? REQUEST_MESSAGE : LOCAL_DEV_MESSAGE;
        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(message, data));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Password reset successfully. Please sign in again.", null));
    }

    /**
     * Request a hashed 6-digit OTP for password reset.
     */
    @PostMapping("/password-reset/request-otp")
    public ResponseEntity<ApiResponse<OTPResponse>> requestOTP(
            @Valid @RequestBody RequestOTPRequest request,
            HttpServletRequest httpRequest) {
        LocalDateTime expiresAt = otpService.generateAndSendOTP(request.email(), httpRequest.getRemoteAddr());
        OTPResponse data = new OTPResponse(
                "OTP sent successfully",
                expiresAt,
                otpService.getOTPExpirySeconds()
        );
        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok(OTP_MESSAGE, data));
    }

    /**
     * Verify a password reset OTP code and return a single-use SHA-256-backed reset token.
     */
    @PostMapping("/password-reset/verify-otp")
    public ResponseEntity<ApiResponse<VerifyOTPResponse>> verifyOTP(@Valid @RequestBody VerifyOTPRequest request) {
        PasswordResetOTPService.VerifyOTPResult result = otpService.verifyOTP(request.email(), request.otpCode());
        VerifyOTPResponse data = new VerifyOTPResponse(
                "OTP verified successfully. You can now reset your password.",
                result.otpId(),
                result.resetToken()
        );
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("OTP verified successfully", data));
    }

    /**
     * Resend a password reset OTP code.
     */
    @PostMapping("/password-reset/resend-otp")
    public ResponseEntity<ApiResponse<OTPResponse>> resendOTP(
            @Valid @RequestBody RequestOTPRequest request,
            HttpServletRequest httpRequest) {
        return requestOTP(request, httpRequest);
    }

    private boolean isLoopback(String remoteAddress) {
        if (remoteAddress == null || remoteAddress.isBlank()) return false;
        try {
            return InetAddress.getByName(remoteAddress).isLoopbackAddress();
        } catch (UnknownHostException ex) {
            return false;
        }
    }
}

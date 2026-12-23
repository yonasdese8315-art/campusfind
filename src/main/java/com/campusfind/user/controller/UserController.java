package com.campusfind.user.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.dto.request.VerifyEmailOTPRequest;
import com.campusfind.dto.response.OTPResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.service.EmailVerificationService;
import com.campusfind.user.dto.ChangePasswordRequest;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.dto.UserUpdateRequest;
import com.campusfind.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/users")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class UserController {
    private final UserService userService;
    private final EmailVerificationService emailVerificationService;

    public UserController(UserService userService, EmailVerificationService emailVerificationService) {
        this.userService = userService;
        this.emailVerificationService = emailVerificationService;
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> getMyProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok("Profile retrieved", userService.getUser(userDetails.getUserId()));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateMyProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UserUpdateRequest request) {
        UserResponse updated = userService.updateProfile(userDetails.getUserId(), request);
        return ApiResponse.ok("Profile updated", updated);
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userDetails.getUserId(), request);
        return ApiResponse.ok("Password updated successfully", null);
    }

    @PostMapping("/me/email-verification/request-otp")
    public ResponseEntity<ApiResponse<OTPResponse>> requestEmailVerificationOtp(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        LocalDateTime expiresAt = emailVerificationService.sendVerificationOTP(userDetails.getUserId());
        OTPResponse data = new OTPResponse(
                "Verification code sent",
                expiresAt,
                emailVerificationService.getOtpExpirySeconds());
        return ResponseEntity.accepted()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Verification code sent to your email address.", data));
    }

    @PostMapping("/me/email-verification/verify-otp")
    public ResponseEntity<ApiResponse<UserResponse>> verifyEmailOtp(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody VerifyEmailOTPRequest request) {
        UserResponse updated = emailVerificationService.verifyEmailOTP(
                userDetails.getUserId(), request.otpCode());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(ApiResponse.ok("Email address verified successfully.", updated));
    }
}

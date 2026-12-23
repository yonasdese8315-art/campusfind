package com.campusfind.dto.response;

public record VerifyOTPResponse(
    String message,
    Long otpId,
    String resetToken
) {}

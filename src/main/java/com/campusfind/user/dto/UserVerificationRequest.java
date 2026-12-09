package com.campusfind.user.dto;

public record UserVerificationRequest(
        Boolean emailVerified,
        Boolean phoneVerified
) {
}

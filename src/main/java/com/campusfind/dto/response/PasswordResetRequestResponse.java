package com.campusfind.dto.response;

/** Optional one-time reset link returned only by the localhost development flow. */
public record PasswordResetRequestResponse(String devResetLink) {
}

package com.campusfind.auth.dto;

import com.campusfind.user.dto.UserResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
}

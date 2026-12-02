package com.campusfind.dto.response;

public record LoginResponse(
        String message,
        UserResponse user
) {
}
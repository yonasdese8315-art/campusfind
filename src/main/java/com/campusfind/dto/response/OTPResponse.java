package com.campusfind.dto.response;

import java.time.LocalDateTime;

public record OTPResponse(
    String message,
    LocalDateTime expiresAt,
    int expirySeconds
) {}

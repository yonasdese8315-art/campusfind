package com.campusfind.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record UserResponse(
        Integer userId,
        String fullName,
        String email,
        String phone,
        String affiliation,
        String accountStatus,
        LocalDateTime createdAt,
        List<String> roles
) {
}
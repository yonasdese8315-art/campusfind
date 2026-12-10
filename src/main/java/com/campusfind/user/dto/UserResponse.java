package com.campusfind.user.dto;

import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.UserType;

import java.time.LocalDateTime;
import java.util.List;

public record UserResponse(
        Integer userId,
        String fullName,
        String email,
        String phone,
        UserType userType,
        AccountStatus accountStatus,
        boolean emailVerified,
        boolean phoneVerified,
        LocalDateTime createdAt,
        List<String> roles
) {
}

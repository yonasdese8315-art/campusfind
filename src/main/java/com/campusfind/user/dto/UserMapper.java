package com.campusfind.user.dto;

import com.campusfind.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {
    public UserResponse toResponse(User user, List<String> roles) {
        return new UserResponse(
                user.getUserId(),
                user.getPublicId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getUserType(),
                user.getAccountStatus(),
                user.isEmailVerified(),
                user.isPhoneVerified(),
                user.getCreatedAt(),
                roles
        );
    }
}

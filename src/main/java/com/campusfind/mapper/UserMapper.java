package com.campusfind.mapper;

import com.campusfind.dto.response.UserResponse;
import com.campusfind.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {
    public UserResponse toResponse(User user, List<String> roles) {
        return new UserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getAffiliation(),
                user.getAccountStatus(),
                user.getCreatedAt(),
                roles
        );
    }
}

package com.campusfind.user.service;

import com.campusfind.user.dto.ChangePasswordRequest;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.dto.UserUpdateRequest;
import com.campusfind.user.dto.UserVerificationRequest;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Set;

public interface UserService {
    UserResponse getUser(Integer userId);

    List<UserResponse> getUsers();

    List<UserResponse> getUsers(AccountStatus status, UserType userType);
    
    Page<UserResponse> getUsersPage(AccountStatus status, UserType userType, Pageable pageable);

    UserResponse updateProfile(Integer userId, UserUpdateRequest request);

    void changePassword(Integer userId, ChangePasswordRequest request);

    UserResponse updateAccountStatus(Integer actorUserId, Integer targetUserId, AccountStatus accountStatus);

    UserResponse updateUserRoles(Integer actorUserId, Integer targetUserId, Set<RoleName> roleNames);

    UserResponse updateVerification(Integer actorUserId, Integer targetUserId, UserVerificationRequest request);

    Role findOrCreateRole(RoleName roleName);

    UserResponse toUserResponse(User user);

    UserResponse toUserResponse(User user, List<String> roles);
}

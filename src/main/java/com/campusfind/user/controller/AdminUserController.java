package com.campusfind.user.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.user.dto.RoleAssignmentRequest;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.dto.UserStatusRequest;
import com.campusfind.user.dto.UserVerificationRequest;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<List<UserResponse>> getUsers(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) UserType userType) {
        return ApiResponse.ok("Users retrieved", userService.getUsers(status, userType));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserResponse> getUser(@PathVariable Integer id) {
        return ApiResponse.ok("User retrieved", userService.getUser(id));
    }

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiResponse<UserResponse> updateAccountStatus(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody UserStatusRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok(
                "Account status updated",
                userService.updateAccountStatus(actorId, id, request.accountStatus())
        );
    }

    @PutMapping("/{id}/roles")
    public ApiResponse<UserResponse> updateUserRoles(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody RoleAssignmentRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok(
                "User roles updated",
                userService.updateUserRoles(actorId, id, request.roles())
        );
    }

    @RequestMapping(value = "/{id}/verification", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiResponse<UserResponse> updateVerification(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @RequestBody UserVerificationRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok(
                "User verification updated",
                userService.updateVerification(actorId, id, request)
        );
    }
}

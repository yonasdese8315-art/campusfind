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
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class AdminUserController {
    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<?> getUsers(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) UserType userType,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        
        // If page/size provided, use pagination
        if (page != null && size != null) {
            org.springframework.data.domain.Pageable pageable = 
                org.springframework.data.domain.PageRequest.of(
                    Math.max(0, page), 
                    Math.min(Math.max(1, size), 100)); // Max 100 per page
            
            org.springframework.data.domain.Page<UserResponse> userPage = 
                userService.getUsersPage(status, userType, pageable);
            
            com.campusfind.common.response.PageResponse<UserResponse> pageResponse =
                com.campusfind.common.response.PageResponse.of(userPage);
            
            return ApiResponse.ok(
                String.format("Retrieved %d users (page %d of %d)", 
                    userPage.getNumberOfElements(),
                    userPage.getNumber() + 1,
                    userPage.getTotalPages()),
                pageResponse);
        }
        
        // Default: return all users (backward compatible)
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

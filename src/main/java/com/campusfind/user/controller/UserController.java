package com.campusfind.user.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.security.CustomUserDetailsService;
import com.campusfind.user.dto.ChangePasswordRequest;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.dto.UserUpdateRequest;
import com.campusfind.user.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;
    private final CustomUserDetailsService userDetailsService;

    public UserController(UserService userService, CustomUserDetailsService userDetailsService) {
        this.userService = userService;
        this.userDetailsService = userDetailsService;
    }

    @GetMapping("/me")
    public ApiResponse<UserResponse> getMyProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ApiResponse.ok("Profile retrieved", userService.getUser(userDetails.getUserId()));
    }

    @PutMapping("/me")
    public ApiResponse<UserResponse> updateMyProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UserUpdateRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        UserResponse updated = userService.updateProfile(userDetails.getUserId(), request);
        refreshSessionSecurityContext(userDetails.getUserId(), httpRequest, httpResponse);
        return ApiResponse.ok("Profile updated", updated);
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userDetails.getUserId(), request);
        return ApiResponse.ok("Password updated successfully", null);
    }

    private void refreshSessionSecurityContext(Integer userId,
                                               HttpServletRequest httpRequest,
                                               HttpServletResponse httpResponse) {
        if (httpRequest == null || httpRequest.getSession(false) == null) {
            return;
        }
        UserDetails refreshed = userDetailsService.loadUserById(userId);
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(
                refreshed,
                null,
                refreshed.getAuthorities()
        ));
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, httpRequest, httpResponse);
    }
}

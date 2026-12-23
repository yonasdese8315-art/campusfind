package com.campusfind.dashboard.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.dashboard.dto.AdminDashboardResponse;
import com.campusfind.dashboard.dto.OfficerDashboardResponse;
import com.campusfind.dashboard.dto.UserDashboardResponse;
import com.campusfind.dashboard.service.DashboardService;
import com.campusfind.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminDashboardResponse> getAdminDashboard() {
        return ApiResponse.ok("Administrative overview retrieved", dashboardService.getAdminDashboard());
    }

    @GetMapping("/officer")
    @PreAuthorize("hasRole('OFFICER')")
    public ApiResponse<OfficerDashboardResponse> getOfficerDashboard(
            @AuthenticationPrincipal CustomUserDetails officer) {
        return ApiResponse.ok("Officer dashboard retrieved", dashboardService.getOfficerDashboard(officer.getUserId()));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    public ApiResponse<UserDashboardResponse> getUserDashboard(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("User dashboard retrieved", dashboardService.getUserDashboard(user.getUserId()));
    }
}

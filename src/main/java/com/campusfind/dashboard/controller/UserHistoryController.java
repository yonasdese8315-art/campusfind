package com.campusfind.dashboard.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.dashboard.dto.UserHistoryResponse;
import com.campusfind.dashboard.service.DashboardService;
import com.campusfind.security.CustomUserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/users/me/history")
@PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
public class UserHistoryController {
    private final DashboardService dashboardService;

    public UserHistoryController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResponse<List<UserHistoryResponse>> getMyHistory(
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Personal history retrieved", dashboardService.getMyHistory(user.getUserId()));
    }
}

package com.campusfind.dashboard.service;

import com.campusfind.dashboard.dto.AdminDashboardResponse;
import com.campusfind.dashboard.dto.OfficerDashboardResponse;
import com.campusfind.dashboard.dto.UserDashboardResponse;
import com.campusfind.dashboard.dto.UserHistoryResponse;
import java.util.List;

public interface DashboardService {
    AdminDashboardResponse getAdminDashboard();
    OfficerDashboardResponse getOfficerDashboard(Integer officerUserId);
    UserDashboardResponse getUserDashboard(Integer userId);
    List<UserHistoryResponse> getMyHistory(Integer userId);
}

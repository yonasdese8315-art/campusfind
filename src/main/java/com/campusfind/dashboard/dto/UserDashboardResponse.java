package com.campusfind.dashboard.dto;

import java.util.List;

public record UserDashboardResponse(
        long myLostReports,
        long myFoundReports,
        long myPendingClaims,
        long myApprovedClaims,
        long myRejectedClaims,
        long myClaimsAwaitingAdditionalInformation,
        long unreadNotifications,
        List<UserHistoryResponse> recentHistory
) { }

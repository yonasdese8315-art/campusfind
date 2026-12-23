package com.campusfind.item.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.ReportReviewRequest;
import com.campusfind.item.service.ItemService;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/officer/items")
@PreAuthorize("hasRole('OFFICER')")
public class OfficerItemController {
    private final ItemService itemService;

    public OfficerItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping("/pending-review")
    public ApiResponse<List<ItemResponse>> getFoundReportsPendingReview() {
        return ApiResponse.ok("Found reports awaiting review", itemService.getFoundReportsPendingReview());
    }

    @GetMapping("/awaiting-receipt")
    public ApiResponse<List<ItemResponse>> getFoundReportsAwaitingReceipt() {
        return ApiResponse.ok("Approved found reports awaiting office receipt", itemService.getFoundReportsAwaitingReceipt());
    }

    @PatchMapping("/{reportPublicId}/review")
    public ApiResponse<ItemResponse> reviewFoundReport(
            @PathVariable UUID reportPublicId,
            @AuthenticationPrincipal CustomUserDetails officer,
            @Valid @RequestBody ReportReviewRequest request) {
        return ApiResponse.ok("Found report reviewed", itemService.reviewFoundReport(
                reportPublicId, officer.getUserId(), request));
    }
}

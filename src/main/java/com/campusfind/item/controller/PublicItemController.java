package com.campusfind.item.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.item.dto.PublicItemResponse;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.service.ItemService;
import com.campusfind.security.CustomUserDetails;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Public, privacy-minimized read endpoints for the campus item catalog. */
@RestController
@RequestMapping("/api/public/items")
public class PublicItemController {
    private final ItemService itemService;

    public PublicItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @GetMapping
    public ApiResponse<List<PublicItemResponse>> searchItems(
            @RequestParam(required = false) ReportType reportType,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Integer locationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportedFromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportedToDate,
            @AuthenticationPrincipal CustomUserDetails viewer) {
        return ApiResponse.ok("Items retrieved", itemService.searchPublicItems(
                reportType, status, categoryId, locationId, fromDate, toDate, keyword,
                reportedFromDate, reportedToDate, viewer == null ? null : viewer.getUserId()));
    }

    @GetMapping("/page")
    public ApiResponse<Page<PublicItemResponse>> searchItemsPage(
            @RequestParam(required = false) ReportType reportType,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Integer locationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportedFromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportedToDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "newest") String order,
            @AuthenticationPrincipal CustomUserDetails viewer) {
        if (page < 0 || size < 1 || size > 50) {
            throw new BadRequestException("page must be zero or greater and size must be between 1 and 50");
        }
        Sort.Direction direction = switch (order.toLowerCase(java.util.Locale.ROOT)) {
            case "newest" -> Sort.Direction.DESC;
            case "oldest" -> Sort.Direction.ASC;
            default -> throw new BadRequestException("order must be either newest or oldest");
        };
        PageRequest pageable = PageRequest.of(page, size, Sort.by(
                new Sort.Order(direction, "createdAt"), new Sort.Order(direction, "reportId")));
        return ApiResponse.ok("Items retrieved", itemService.searchPublicItemsPage(
                reportType, status, categoryId, locationId, fromDate, toDate, keyword,
                reportedFromDate, reportedToDate, pageable, viewer == null ? null : viewer.getUserId()));
    }

    @GetMapping("/{publicId}")
    public ApiResponse<PublicItemResponse> getItem(@PathVariable UUID publicId,
            @AuthenticationPrincipal CustomUserDetails viewer) {
        return ApiResponse.ok("Item retrieved", itemService.getPublicItemByPublicId(publicId,
                viewer == null ? null : viewer.getUserId()));
    }
}

package com.campusfind.item.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.item.dto.CreateItemRequest;
import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.ItemStatusUpdateRequest;
import com.campusfind.item.dto.UpdateItemRequest;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.service.ItemService;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/items")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class ItemController {
    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'OFFICER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ItemResponse> createItem(
            @AuthenticationPrincipal CustomUserDetails actor,
            @Valid @RequestBody CreateItemRequest request) {
        return ApiResponse.ok("Item report created", itemService.createItem(actor.getUserId(), request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('OFFICER', 'ADMIN')")
    public ApiResponse<List<ItemResponse>> searchItems(
            @RequestParam(required = false) ReportType reportType,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Integer locationId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(
                "Items retrieved",
                itemService.searchItems(reportType, status, categoryId, locationId, fromDate, toDate, keyword)
        );
    }

    @GetMapping("/my")
    public ApiResponse<List<ItemResponse>> getMyItems(@AuthenticationPrincipal CustomUserDetails actor) {
        return ApiResponse.ok("My item reports retrieved", itemService.getMyItems(actor.getUserId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ItemResponse> getItem(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id) {
        return ApiResponse.ok("Item retrieved", itemService.getItemById(id, actor.getUserId(), hasOperationalRead(actor)));
    }

    @GetMapping("/public/{publicId}")
    public ApiResponse<ItemResponse> getItemByPublicId(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable UUID publicId) {
        return ApiResponse.ok("Item retrieved",
                itemService.getItemByPublicId(publicId, actor.getUserId(), hasOperationalRead(actor)));
    }

    @PutMapping("/{id}")
    public ApiResponse<ItemResponse> updateItem(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody UpdateItemRequest request) {
        return ApiResponse.ok(
                "Item report updated",
                itemService.updateItem(actor.getUserId(), hasOfficerRole(actor), id, request)
        );
    }

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasRole('OFFICER')")
    public ApiResponse<ItemResponse> updateItemStatus(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody ItemStatusUpdateRequest request) {
        return ApiResponse.ok(
                "Item status updated",
                itemService.updateItemStatus(actor.getUserId(), true, id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteItem(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id) {
        itemService.deleteItem(actor.getUserId(), hasOfficerRole(actor), id);
        return ApiResponse.ok("Item report archived", null);
    }

    private boolean hasOperationalRead(CustomUserDetails actor) {
        if (actor == null) {
            return false;
        }
        return actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER") || role.equals("ROLE_ADMIN"));
    }

    private boolean hasOfficerRole(CustomUserDetails actor) {
        if (actor == null) return false;
        return actor.getAuthorities().stream().map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER"));
    }
}

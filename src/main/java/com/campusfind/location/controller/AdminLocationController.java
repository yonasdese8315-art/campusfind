package com.campusfind.location.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.location.dto.LocationRequest;
import com.campusfind.location.dto.LocationResponse;
import com.campusfind.location.service.LocationService;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/locations")
@PreAuthorize("hasRole('ADMIN')")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class AdminLocationController {
    private final LocationService locationService;

    public AdminLocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    public ApiResponse<List<LocationResponse>> getAllLocations() {
        return ApiResponse.ok("Locations retrieved", locationService.getAllLocations());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LocationResponse> createLocation(
            @AuthenticationPrincipal CustomUserDetails actor,
            @Valid @RequestBody LocationRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok("Campus location created", locationService.createLocation(actorId, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<LocationResponse> updateLocation(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody LocationRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok("Campus location updated", locationService.updateLocation(actorId, id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<LocationResponse> updateLocationStatus(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @RequestBody Map<String, Boolean> body) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        boolean active = Boolean.TRUE.equals(body != null ? body.get("active") : Boolean.FALSE);
        return ApiResponse.ok("Campus location status updated", locationService.updateLocationStatus(actorId, id, active));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteLocation(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        locationService.deleteLocation(actorId, id);
        return ApiResponse.ok("Campus location deleted", null);
    }
}

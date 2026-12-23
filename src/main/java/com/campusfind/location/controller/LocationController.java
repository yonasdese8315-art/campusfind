package com.campusfind.location.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.location.dto.LocationResponse;
import com.campusfind.location.service.LocationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    public ApiResponse<List<LocationResponse>> getLocations(
            @RequestParam(required = false) String category) {
        List<LocationResponse> result = locationService.getActiveLocations(category);
        return ApiResponse.ok("Locations retrieved", result);
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> getCampusConfig() {
        return ApiResponse.ok("Campus location configuration retrieved", locationService.getCampusConfig());
    }

    @GetMapping("/{id}")
    public ApiResponse<LocationResponse> getLocation(@PathVariable Integer id) {
        return ApiResponse.ok("Location retrieved", locationService.getLocationById(id));
    }
}

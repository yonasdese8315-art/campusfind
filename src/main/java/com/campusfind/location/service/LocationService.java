package com.campusfind.location.service;

import com.campusfind.location.dto.LocationRequest;
import com.campusfind.location.dto.LocationResponse;

import java.util.List;
import java.util.Map;

public interface LocationService {
    List<LocationResponse> getActiveLocations(String category);

    List<LocationResponse> getAllLocations();

    LocationResponse getLocationById(Integer locationId);

    Map<String, Object> getCampusConfig();

    LocationResponse createLocation(Integer actorUserId, LocationRequest request);

    LocationResponse updateLocation(Integer actorUserId, Integer locationId, LocationRequest request);

    LocationResponse updateLocationStatus(Integer actorUserId, Integer locationId, boolean active);

    void deleteLocation(Integer actorUserId, Integer locationId);
}

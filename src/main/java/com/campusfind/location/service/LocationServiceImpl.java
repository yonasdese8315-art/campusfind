package com.campusfind.location.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.location.dto.LocationMapper;
import com.campusfind.location.dto.LocationRequest;
import com.campusfind.location.dto.LocationResponse;
import com.campusfind.location.entity.Location;
import com.campusfind.location.entity.LocationCategory;
import com.campusfind.location.repository.LocationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class LocationServiceImpl implements LocationService {
    private final LocationRepository locationRepository;
    private final ItemReportRepository itemReportRepository;
    private final LocationMapper locationMapper;
    private final AuditLogService auditLogService;
    private final String defaultCampusName;

    public LocationServiceImpl(
            LocationRepository locationRepository,
            ItemReportRepository itemReportRepository,
            LocationMapper locationMapper,
            AuditLogService auditLogService,
            @Value("${app.campus.name:Bahir Dar University - Polytechnic Campus}") String defaultCampusName) {
        this.locationRepository = locationRepository;
        this.itemReportRepository = itemReportRepository;
        this.locationMapper = locationMapper;
        this.auditLogService = auditLogService;
        this.defaultCampusName = defaultCampusName;
    }

    @Override
    @Cacheable(value = "locations", key = "#category == null || #category.isBlank() ? 'ALL' : #category.trim().toUpperCase()")
    @Transactional(readOnly = true)
    public List<LocationResponse> getActiveLocations(String category) {
        List<Location> locations;
        if (category != null && !category.isBlank()) {
            LocationCategory resolved = LocationCategory.fromString(category);
            locations = locationRepository.findByLocationCategoryAndActiveTrueOrderByBuildingNameAsc(resolved.name());
        } else {
            locations = locationRepository.findByActiveTrueOrderByLocationCategoryAscBuildingNameAsc();
        }
        return locations.stream().map(locationMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponse> getAllLocations() {
        return locationRepository.findAllByOrderByActiveDescLocationCategoryAscBuildingNameAsc().stream()
                .map(locationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LocationResponse getLocationById(Integer locationId) {
        Location location = locationRepository.findById(locationId).filter(Location::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active campus location not found"));
        return locationMapper.toResponse(location);
    }

    @Override
    public Map<String, Object> getCampusConfig() {
        List<Map<String, String>> categories = Arrays.stream(LocationCategory.values())
                .map(cat -> Map.of("value", cat.name(), "label", cat.getLabel()))
                .toList();
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("campusName", defaultCampusName);
        config.put("categories", categories);
        return config;
    }

    @Override
    @CacheEvict(value = "locations", allEntries = true)
    @Transactional
    public LocationResponse createLocation(Integer actorUserId, LocationRequest request) {
        String buildingName = request.buildingName().trim();
        String roomNumber = InputNormalizer.blankToNull(request.roomNumber());
        String campusName = InputNormalizer.blankToNull(request.campusName());
        if (campusName == null) {
            campusName = defaultCampusName;
        }
        LocationCategory category = LocationCategory.fromString(request.locationCategory());

        boolean duplicate = locationRepository.findAll().stream()
                .anyMatch(existing -> existing.getBuildingName().equalsIgnoreCase(buildingName)
                        && Objects.equals(
                                InputNormalizer.blankToNull(existing.getRoomNumber()) == null
                                        ? null
                                        : existing.getRoomNumber().trim().toLowerCase(),
                                roomNumber == null ? null : roomNumber.toLowerCase()));
        if (duplicate) {
            throw new ConflictException("A campus location with this building and area already exists");
        }

        Location location = new Location();
        location.setCampusName(campusName);
        location.setLocationCategory(category.name());
        location.setBuildingName(buildingName);
        location.setRoomNumber(roomNumber);
        location.setDescription(InputNormalizer.blankToNull(request.description()));
        applyCoordinates(location, request, actorUserId, true);
        location.setDraft(!location.isCoordinatesVerified());
        location.setActive(location.isCoordinatesVerified() && (request.active() == null || request.active()));
        Location saved = locationRepository.save(location);

        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "CREATE_LOCATION", "LOCATION",
                    saved.getLocationId().toString(), "Created campus location " + saved.getFormattedName());
        }
        return locationMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "locations", allEntries = true)
    @Transactional
    public LocationResponse updateLocation(Integer actorUserId, Integer locationId, LocationRequest request) {
        Location location = findLocation(locationId);
        String buildingName = request.buildingName().trim();
        String roomNumber = InputNormalizer.blankToNull(request.roomNumber());
        String campusName = InputNormalizer.blankToNull(request.campusName());
        LocationCategory category = LocationCategory.fromString(request.locationCategory());

        boolean duplicate = locationRepository.findAll().stream()
                .filter(existing -> !existing.getLocationId().equals(locationId))
                .anyMatch(existing -> existing.getBuildingName().equalsIgnoreCase(buildingName)
                        && Objects.equals(
                                InputNormalizer.blankToNull(existing.getRoomNumber()) == null
                                        ? null
                                        : existing.getRoomNumber().trim().toLowerCase(),
                                roomNumber == null ? null : roomNumber.toLowerCase()));
        if (duplicate) {
            throw new ConflictException("Another campus location already uses this building and area");
        }

        location.setCampusName(campusName != null ? campusName : defaultCampusName);
        location.setLocationCategory(category.name());
        location.setBuildingName(buildingName);
        location.setRoomNumber(roomNumber);
        location.setDescription(InputNormalizer.blankToNull(request.description()));
        boolean coordinatesProvided = request.coordinatesVerified() != null
                || request.latitude() != null || request.longitude() != null;
        if (coordinatesProvided) {
            applyCoordinates(location, request, actorUserId, false);
            location.setDraft(!location.isCoordinatesVerified());
            if (location.isDraft()) {
                location.setActive(false);
            } else if (request.active() != null) {
                location.setActive(request.active());
            }
        } else if (request.active() != null) {
            location.setActive(request.active());
        }
        Location saved = locationRepository.save(location);

        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "UPDATE_LOCATION", "LOCATION",
                    saved.getLocationId().toString(), "Updated campus location " + saved.getFormattedName());
        }
        return locationMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "locations", allEntries = true)
    @Transactional
    public LocationResponse updateLocationStatus(Integer actorUserId, Integer locationId, boolean active) {
        Location location = findLocation(locationId);
        if (active && location.isDraft()) {
            throw new BadRequestException("Verify this location's coordinates before activating it");
        }
        location.setActive(active);
        Location saved = locationRepository.save(location);
        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "UPDATE_LOCATION_STATUS", "LOCATION",
                    saved.getLocationId().toString(), "Set location active=" + active);
        }
        return locationMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "locations", allEntries = true)
    @Transactional
    public void deleteLocation(Integer actorUserId, Integer locationId) {
        Location location = findLocation(locationId);
        updateLocationStatus(actorUserId, locationId, false);
    }

    private Location findLocation(Integer locationId) {
        return locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Campus location not found"));
    }

    private void applyCoordinates(Location location, LocationRequest request, Integer actorUserId, boolean creating) {
        BigDecimal latitude = request.latitude();
        BigDecimal longitude = request.longitude();
        if ((latitude == null) != (longitude == null)) {
            throw new BadRequestException("Latitude and longitude must be provided together");
        }
        if (latitude != null && (latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0
                || longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw new BadRequestException("Coordinates are outside the valid latitude/longitude range");
        }

        boolean verified = Boolean.TRUE.equals(request.coordinatesVerified());
        if (verified && (latitude == null || longitude == null)) {
            throw new BadRequestException("Coordinates are required before they can be verified");
        }
        String source = InputNormalizer.blankToNull(request.coordinateSource());
        if (verified && (source == null || actorUserId == null)) {
            throw new BadRequestException("A verification source and authenticated administrator are required");
        }

        if (creating || request.coordinatesVerified() != null || latitude != null || longitude != null) {
            location.setLatitude(latitude);
            location.setLongitude(longitude);
            location.setCoordinatesVerified(verified);
            location.setCoordinateSource(verified ? source : source);
            location.setCoordinatesVerifiedAt(verified ? LocalDateTime.now(ZoneOffset.UTC) : null);
            location.setCoordinatesVerifiedByUserId(verified ? actorUserId : null);
        }
    }
}

package com.campusfind.location.dto;

import com.campusfind.location.entity.Location;
import com.campusfind.location.entity.LocationCategory;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {
    public LocationResponse toResponse(Location location) {
        String category = location.getLocationCategory() != null && !location.getLocationCategory().isBlank()
                ? location.getLocationCategory()
                : LocationCategory.OTHER.name();
        return new LocationResponse(
                location.getLocationId(),
                location.getCampusName(),
                category,
                LocationCategory.labelFor(category),
                location.getBuildingName(),
                location.getRoomNumber(),
                location.getDescription(),
                location.isActive(),
                location.getFormattedName(),
                location.getLatitude(),
                location.getLongitude(),
                location.isCoordinatesVerified(),
                location.getCoordinateSource(),
                location.getCoordinatesVerifiedAt(),
                location.getCoordinatesVerifiedByUserId(),
                location.isDraft()
        );
    }
}

package com.campusfind.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record LocationRequest(
        @Size(max = 120) String campusName,
        @Size(max = 60) String locationCategory,
        @NotBlank(message = "Building or area name is required") @Size(max = 100) String buildingName,
        @Size(max = 50) String roomNumber,
        @Size(max = 255) String description,
        @DecimalMin(value = "-90.000000") @DecimalMax(value = "90.000000") BigDecimal latitude,
        @DecimalMin(value = "-180.000000") @DecimalMax(value = "180.000000") BigDecimal longitude,
        Boolean coordinatesVerified,
        @Size(max = 250) String coordinateSource,
        Boolean active
) {
    public LocationRequest(String buildingName, String roomNumber, String description) {
        this(null, null, buildingName, roomNumber, description, null, null, null, null, Boolean.TRUE);
    }
}

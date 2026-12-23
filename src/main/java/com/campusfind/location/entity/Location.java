package com.campusfind.location.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(name = "LOCATIONS", schema = "dbo")
public class Location {
    public static final String DEFAULT_CAMPUS_NAME = "Bahir Dar University - Polytechnic Campus";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "location_id")
    private Integer locationId;

    @Column(name = "campus_name", nullable = false, length = 120)
    private String campusName = DEFAULT_CAMPUS_NAME;

    @Column(name = "location_category", nullable = false, length = 60)
    private String locationCategory = LocationCategory.OTHER.name();

    @Column(name = "building_name", nullable = false, length = 100)
    private String buildingName;

    @Column(name = "room_number", length = 50)
    private String roomNumber;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "coordinates_verified", nullable = false)
    private boolean coordinatesVerified;

    @Column(name = "coordinate_source", length = 250)
    private String coordinateSource;

    @Column(name = "coordinates_verified_at")
    private LocalDateTime coordinatesVerifiedAt;

    @Column(name = "coordinates_verified_by_user_id")
    private Integer coordinatesVerifiedByUserId;

    @Column(name = "is_draft", nullable = false)
    private boolean draft;

    @PrePersist
    void applyDefaults() {
        if (campusName == null || campusName.isBlank()) {
            campusName = DEFAULT_CAMPUS_NAME;
        }
        if (locationCategory == null || locationCategory.isBlank()) {
            locationCategory = LocationCategory.OTHER.name();
        }
    }

    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer locationId) { this.locationId = locationId; }

    public String getCampusName() { return campusName; }
    public void setCampusName(String campusName) { this.campusName = campusName; }

    public String getLocationCategory() { return locationCategory; }
    public void setLocationCategory(String locationCategory) { this.locationCategory = locationCategory; }

    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }

    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public boolean isCoordinatesVerified() { return coordinatesVerified; }
    public void setCoordinatesVerified(boolean coordinatesVerified) { this.coordinatesVerified = coordinatesVerified; }

    public String getCoordinateSource() { return coordinateSource; }
    public void setCoordinateSource(String coordinateSource) { this.coordinateSource = coordinateSource; }

    public LocalDateTime getCoordinatesVerifiedAt() { return coordinatesVerifiedAt; }
    public void setCoordinatesVerifiedAt(LocalDateTime coordinatesVerifiedAt) { this.coordinatesVerifiedAt = coordinatesVerifiedAt; }

    public Integer getCoordinatesVerifiedByUserId() { return coordinatesVerifiedByUserId; }
    public void setCoordinatesVerifiedByUserId(Integer coordinatesVerifiedByUserId) { this.coordinatesVerifiedByUserId = coordinatesVerifiedByUserId; }

    public boolean isDraft() { return draft; }
    public void setDraft(boolean draft) { this.draft = draft; }

    public String getFormattedName() {
        if (roomNumber != null && !roomNumber.isBlank()) {
            return buildingName + " - " + roomNumber;
        }
        return buildingName;
    }
}

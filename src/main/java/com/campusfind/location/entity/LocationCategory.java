package com.campusfind.location.entity;

import com.campusfind.common.exception.BadRequestException;

import java.util.Locale;

public enum LocationCategory {
    ACADEMIC_BUILDING("Academic Buildings"),
    LIBRARY("Library"),
    LABORATORY("Laboratories"),
    CAFETERIA("Cafeteria"),
    STUDENT_SERVICE("Student Service Areas"),
    ADMINISTRATION("Administrative Offices"),
    DORMITORY("Dormitory Areas"),
    SPORTS_RECREATION("Sports & Recreation Areas"),
    OTHER("Other Campus Locations");

    private final String label;

    LocationCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static LocationCategory fromString(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return LocationCategory.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Unsupported campus location category: " + value);
        }
    }

    public static String labelFor(String value) {
        if (value == null || value.isBlank()) {
            return OTHER.label;
        }
        try {
            return fromString(value).label;
        } catch (BadRequestException ex) {
            return value;
        }
    }
}

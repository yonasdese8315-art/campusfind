package com.campusfind.item.entity;

import com.campusfind.common.exception.BadRequestException;

import java.util.Locale;

public enum ReportType {
    LOST,
    FOUND;

    public static ReportType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("reportType must be LOST or FOUND");
        }
        try {
            return ReportType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("reportType must be LOST or FOUND");
        }
    }
}

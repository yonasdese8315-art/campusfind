package com.campusfind.item.entity;

import com.campusfind.common.exception.BadRequestException;

import java.util.Locale;

public enum ItemStatus {
    LOST,
    FOUND,
    IN_OFFICE,
    CLAIMED,
    RETURNED,
    CLOSED;

    public static ItemStatus fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("status must be LOST, FOUND, IN_OFFICE, CLAIMED, RETURNED, or CLOSED");
        }
        try {
            return ItemStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("status must be LOST, FOUND, IN_OFFICE, CLAIMED, RETURNED, or CLOSED");
        }
    }
}

package com.campusfind.user.entity;

import com.campusfind.common.exception.BadRequestException;

import java.util.Locale;

public enum UserType {
    STUDENT,
    STAFF,
    GUEST,
    EXTERNAL;

    public static UserType fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("userType must be STUDENT, STAFF, GUEST, or EXTERNAL");
        }
        try {
            return UserType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("userType must be STUDENT, STAFF, GUEST, or EXTERNAL");
        }
    }
}

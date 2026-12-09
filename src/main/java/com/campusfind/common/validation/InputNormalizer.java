package com.campusfind.common.validation;

import java.util.Locale;

public final class InputNormalizer {
    private InputNormalizer() {
    }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

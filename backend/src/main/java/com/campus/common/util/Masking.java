package com.campus.common.util;

public final class Masking {
    private Masking() {}
    public static String redact(String value) {
        return value == null || value.isEmpty() ? value : "[REDACTED]";
    }
    public static String phone(String value) {
        if (value == null || value.isEmpty()) return value;
        if (value.length() != 11 || !value.chars().allMatch(Character::isDigit)) return "[REDACTED]";
        return value.substring(0, 3) + "****" + value.substring(7);
    }
}

package com.helpbridge.service;

import com.helpbridge.exception.ValidationException;

import java.util.regex.Pattern;

/** Reusable input checks. Each method throws a ValidationException with a user-friendly message. */
public final class Validators {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");

    private Validators() {
    }

    public static String text(String value, String field, int min, int max) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) {
            throw new ValidationException(field + " is required.");
        }
        if (v.length() < min) {
            throw new ValidationException(field + " must be at least " + min + " characters.");
        }
        if (v.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return v;
    }

    public static String email(String value) {
        String v = text(value, "Email", 5, 120);
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("Please enter a valid email address, for example name@company.com.");
        }
        return v;
    }

    public static String username(String value) {
        String v = value == null ? "" : value.trim();
        if (!USERNAME.matcher(v).matches()) {
            throw new ValidationException("Username must be 3-50 characters: letters, numbers, dot, dash or underscore.");
        }
        return v;
    }

    public static void password(String value) {
        if (value == null || value.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        if (value.length() > 64) {
            throw new ValidationException("Password must be at most 64 characters.");
        }
    }

    public static <T> T required(T value, String field) {
        if (value == null) {
            throw new ValidationException("Please choose a " + field + ".");
        }
        return value;
    }

    public static void check(boolean condition, String message) {
        if (!condition) {
            throw new ValidationException(message);
        }
    }
}

package com.smartlibrary.util;

import com.smartlibrary.exception.LibraryException;

import java.util.regex.Pattern;

/**
 * Form ve servis katmanı için metin temizleme ve doğrulama yardımcıları.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static String safeTrim(String text) {
        return text == null ? "" : text.trim();
    }

    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static String requireNotBlank(String value, String fieldLabel) {
        String trimmed = safeTrim(value);
        if (trimmed.isEmpty()) {
            throw new LibraryException(fieldLabel + " alanı zorunludur.");
        }
        return trimmed;
    }

    public static void requireMaxLength(String value, int maxLength, String fieldLabel) {
        if (value != null && value.trim().length() > maxLength) {
            throw new LibraryException(fieldLabel + " en fazla " + maxLength + " karakter olabilir.");
        }
    }
}

package com.smartlibrary.util;

import com.smartlibrary.exception.LibraryException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilTest {

    @Test
    void safeTrim_handlesNullAndWhitespace() {
        assertEquals("", ValidationUtil.safeTrim(null));
        assertEquals("", ValidationUtil.safeTrim("   "));
        assertEquals("merhaba", ValidationUtil.safeTrim("  merhaba \t"));
    }

    @Test
    void isValidEmail_acceptsValidAndRejectsInvalid() {
        assertTrue(ValidationUtil.isValidEmail("ayse.yilmaz@kutuphane.edu"));
        assertTrue(ValidationUtil.isValidEmail("user+1@sub.domain.com"));

        assertFalse(ValidationUtil.isValidEmail(null));
        assertFalse(ValidationUtil.isValidEmail(""));
        assertFalse(ValidationUtil.isValidEmail("@."));
        assertFalse(ValidationUtil.isValidEmail("a@b."));
        assertFalse(ValidationUtil.isValidEmail("plainaddress"));
        assertFalse(ValidationUtil.isValidEmail("user name@domain.com"));
        assertFalse(ValidationUtil.isValidEmail("user@domain.c"));
    }

    @Test
    void requireNotBlank_returnsTrimmedOrThrows() {
        assertEquals("değer", ValidationUtil.requireNotBlank("  değer  ", "Alan"));
        assertThrows(LibraryException.class, () -> ValidationUtil.requireNotBlank(null, "Alan"));
        assertThrows(LibraryException.class, () -> ValidationUtil.requireNotBlank("   ", "Alan"));
    }

    @Test
    void requireMaxLength_enforcesLimit() {
        assertDoesNotThrow(() -> ValidationUtil.requireMaxLength(null, 5, "Alan"));
        assertDoesNotThrow(() -> ValidationUtil.requireMaxLength("  abcde ", 5, "Alan"));
        assertThrows(LibraryException.class, () -> ValidationUtil.requireMaxLength("abcdef", 5, "Alan"));
    }
}

package com.smartlibrary.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void hashAndVerify_validPassword_succeeds() {
        String hash = PasswordUtil.hashPassword("GucluSifre123!");
        assertTrue(hash.startsWith("pbkdf2$65536$"));
        assertEquals(4, hash.split("\\$").length);
        assertTrue(PasswordUtil.verifyPassword("GucluSifre123!", hash));
        assertFalse(PasswordUtil.verifyPassword("YanlisSifre", hash));
    }

    @Test
    void hashPassword_generatesUniqueSalts() {
        String h1 = PasswordUtil.hashPassword("AyniSifre");
        String h2 = PasswordUtil.hashPassword("AyniSifre");
        assertNotEquals(h1, h2);
        assertTrue(PasswordUtil.verifyPassword("AyniSifre", h1));
        assertTrue(PasswordUtil.verifyPassword("AyniSifre", h2));
    }

    @Test
    void verifyPassword_handlesNullEmptyAndMalformedHashes() {
        assertFalse(PasswordUtil.verifyPassword(null, "pbkdf2$65536$abc$def"));
        assertFalse(PasswordUtil.verifyPassword("test", null));
        assertFalse(PasswordUtil.verifyPassword("test", ""));
        assertFalse(PasswordUtil.verifyPassword("test", "plain_text_hash"));
        assertFalse(PasswordUtil.verifyPassword("test", "pbkdf2$not_int$abc$def"));
        assertFalse(PasswordUtil.verifyPassword("test", "pbkdf2$65536$!!!$def"));
    }

    @Test
    void hashPassword_rejectsEmptyInput() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(""));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));
    }
}

package com.smartlibrary.ui;

import com.smartlibrary.ui.components.UiHelper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

class UiHelpersTest {

    @AfterEach
    void resetTheme() {
        ThemeManager.setDarkMode(false);
    }

    @Test
    void extractInitials_handlesStandardHonorificSingleAndBlankNames() {
        assertEquals("AY", UiHelper.extractInitials("Ayşe Yılmaz"));
        assertEquals("SA", UiHelper.extractInitials("Dr. Selim Aksoy"));
        assertEquals("MK", UiHelper.extractInitials("Prof. Dr. Mehmet Kaya"));
        assertEquals("AD", UiHelper.extractInitials("Admin"));
        assertEquals("A", UiHelper.extractInitials("A"));
        assertEquals("?", UiHelper.extractInitials(null));
        assertEquals("?", UiHelper.extractInitials("   "));
    }

    @Test
    void categoryAccentColor_returnsDeterministicValidHexColor() {
        String c1 = UiHelper.categoryAccentColor("Yazılım Mühendisliği");
        String c2 = UiHelper.categoryAccentColor("yazılım mühendisliği");
        String cNull = UiHelper.categoryAccentColor(null);

        assertEquals(c1, c2);
        assertTrue(c1.matches("^#[0-9A-Fa-f]{6}$"));
        assertTrue(cNull.matches("^#[0-9A-Fa-f]{6}$"));
    }

    @Test
    void themeManager_togglesDarkModeAndNotifiesListeners() {
        assertFalse(ThemeManager.isDarkMode());

        AtomicInteger calls = new AtomicInteger(0);
        AtomicBoolean lastValue = new AtomicBoolean(false);
        Consumer<Boolean> listener = dark -> {
            calls.incrementAndGet();
            lastValue.set(dark);
        };

        ThemeManager.addListener(listener);
        try {
            ThemeManager.setDarkMode(true);
            assertTrue(ThemeManager.isDarkMode());
            assertTrue(lastValue.get());
            assertEquals(1, calls.get());

            ThemeManager.setDarkMode(true);
            assertEquals(1, calls.get());

            ThemeManager.toggleTheme();
            assertFalse(ThemeManager.isDarkMode());
            assertFalse(lastValue.get());
            assertEquals(2, calls.get());
        } finally {
            ThemeManager.removeListener(listener);
        }
    }
}

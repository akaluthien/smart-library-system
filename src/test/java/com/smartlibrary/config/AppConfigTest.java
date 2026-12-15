package com.smartlibrary.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppConfigTest {

    @AfterEach
    void restoreWorkspaceConfig() {
        AppConfig.reload();
    }

    @Test
    void loadFromPath_allowsEmptyDbPasswordAndParsesCustomSettings(@TempDir Path tempDir) throws IOException {
        Path cfg = tempDir.resolve("test-config.properties");
        Files.writeString(cfg, String.join("\n",
                "db.url=jdbc:mysql://localhost:3306/test_db",
                "db.username=tester",
                "db.password=",
                "library.loan.days=21",
                "library.max_active_loans=8",
                "library.penalty.daily_rate=7.50",
                "library.noshow.grace_minutes=invalid",
                "library.reservation.hold_hours=72"
        ));

        AppConfig.loadFromPath(cfg);

        assertEquals("jdbc:mysql://localhost:3306/test_db", AppConfig.getDbUrl());
        assertEquals("tester", AppConfig.getDbUsername());
        assertEquals("", AppConfig.getDbPassword());
        assertEquals(21, AppConfig.getLoanDays());
        assertEquals(8, AppConfig.getMaxActiveLoans());
        assertEquals(new BigDecimal("7.50"), AppConfig.getDailyPenaltyRate());
        assertEquals(15, AppConfig.getNoShowGraceMinutes());
        assertEquals(72, AppConfig.getReservationHoldHours());
    }
}

package com.smartlibrary.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DateTimeUtilTest {

    @Test
    void formatters_formatValuesAndHandleNulls() {
        assertEquals("-", DateTimeUtil.formatDate(null));
        assertEquals("-", DateTimeUtil.formatDateTime(null));
        assertEquals("-", DateTimeUtil.formatTime(null));

        assertEquals("14.12.2026", DateTimeUtil.formatDate(LocalDate.of(2026, 12, 14)));
        assertEquals("09:05", DateTimeUtil.formatTime(LocalTime.of(9, 5)));
        assertEquals("14.12.2026 09:05",
                DateTimeUtil.formatDateTime(LocalDateTime.of(2026, 12, 14, 9, 5)));
    }
}

package com.gec.commons;

import static com.gec.assist.XClass.hasOnlyStaticMembers;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.Temporal;
import java.util.concurrent.TimeUnit;

/**
 * <p>XDate utilities tests.</p>
 */
// Test fixture values repeat on purpose.
@SuppressWarnings("PMD.AvoidDuplicateLiterals")
public class XDateTest {

    private static boolean hasThreeMillisecondsDigits(String result) {
        int pointIndex = result.indexOf('.');
        if(pointIndex == -1 || result.length() < pointIndex + 4) {
            return false;
        }
        String millis = result.substring(pointIndex + 1, pointIndex + 4);
        return millis.length() == 3;
    }

    private static String formatEpochRangeElapsedDetails(LocalDateTime start, LocalDateTime end) {
        long epochStart = start.toInstant(ZoneId.systemDefault().getRules().getOffset(start))
                .toEpochMilli();
        long epochEnd = end.toInstant(ZoneId.systemDefault().getRules().getOffset(end))
                .toEpochMilli();

        return XDate.elapsedDetails(epochStart, epochEnd);
    }

    private static long formatEpochRangeElapsedSec(Temporal start, Temporal end) {
        ZonedDateTime zonedStart = LocalDateTime.from(start).atZone(ZoneId.systemDefault());
        long epochStart = zonedStart.toInstant().toEpochMilli();
        ZonedDateTime zonedEnd = LocalDateTime.from(end).atZone(ZoneId.systemDefault());
        long epochEnd = zonedEnd.toInstant().toEpochMilli();

        return XDate.elapsedSecs(epochStart, epochEnd);
    }

    @Test
    @DisplayName("XDate should have only static members")
    public void shouldHaveOnlyStaticMembers() {
        hasOnlyStaticMembers(XDate.class, true);
    }

    @Test
    @DisplayName("XDateTest format()")
    public void format() {
        Instant instant = Instant.parse("2020-01-01T00:00:00Z");
        String result = XDate.format(instant);
        assertEquals("2020-01-01T00:00:00.000Z", result);
        assertTrue(hasThreeMillisecondsDigits(result));
    }

    @Test
    @DisplayName("XDateTest curInstant()")
    public void curInstant() {
        String result = XDate.curInstant();
        assertNotNull(result);
        assertTrue(result.contains("T"));
        assertTrue(result.contains("Z"));
        assertTrue(hasThreeMillisecondsDigits(result));
    }

    @Test
    @DisplayName("XDateTest formatInstant()")
    public void formatInstant() {
        Instant instant = Instant.parse("2020-01-01T00:00:00Z");
        String result = XDate.format(instant);
        assertEquals("2020-01-01T00:00:00.000Z", result, "should be '2020-01-01T00:00:00.000Z'");
        assertTrue(hasThreeMillisecondsDigits(result), "should be true");
    }

    @Test
    @DisplayName("XDateTest formatAsUtc()")
    public void formatAsUtc() {
        String offsetIsoTimestamp = "2024-06-09T14:30:15-04:00";
        String result = XDate.formatAsUtc(offsetIsoTimestamp);
        assertEquals("2024-06-09T18:30:15.000Z", result, "should be '2024-06-09T18:30:15.000Z'");
        assertTrue(hasThreeMillisecondsDigits(result), "should be true");
    }

    @Test
    @DisplayName("XDateTest formatAsYearMonthDay()")
    public void formatAsYearMonthDay() {
        String yymmdd = "240609";
        String result = XDate.formatAsYYYY(yymmdd);
        assertEquals("20240609", result, "should be '20240609'");
    }

    @Test
    @DisplayName("XDateTest elapsedDetails() complete entries")
    void elapsedDetails() {
        assertNull(XDate.elapsedDetails(null, LocalDateTime.now()));

        assertNull(XDate.elapsedDetails(LocalDateTime.now(), null));

        LocalDateTime start1 = LocalDateTime
                .of(2023, 1, 1, 10, 0);
        LocalDateTime end1 = LocalDateTime
                .of(2023, 1, 1, 8, 0);
        String r1 = formatEpochRangeElapsedDetails(start1, end1);
        assertTrue(r1.contains("22h"));

        LocalDateTime start2 = LocalDateTime
                .of(2020, 1, 1, 10, 0);
        LocalDateTime end2 = LocalDateTime
                .of(2023, 3, 2, 10, 0);
        String r2 = formatEpochRangeElapsedDetails(start2, end2);
        assertTrue(r2.contains("3Y"));
        assertTrue(r2.contains("2M"));
        assertTrue(r2.contains("1D"));

        LocalDateTime start3 = LocalDateTime
                .of(2023, 1, 1, 10, 15, 30, 123_000_000);
        LocalDateTime end3 = LocalDateTime
                .of(2023, 1, 1, 12, 17, 45, 456_000_000);
        String r3 = formatEpochRangeElapsedDetails(start3, end3);
        assertTrue(r3.contains("2h"));
        assertTrue(r3.contains("2m"));
        assertTrue(r3.contains("15s"));
        assertTrue(r3.contains("333u"));

        LocalDateTime same = LocalDateTime
                .of(2023, 1, 1, 10, 0);
        String r4 = formatEpochRangeElapsedDetails(same, same);
        assertEquals("", r4);
    }

    @Test
    @DisplayName("XDateTest elapsedSecs()")
    void elapsedSecs() {

        assertEquals(0, XDate.elapsedSecs(null, LocalDateTime.now()));

        assertEquals(0, XDate.elapsedSecs(LocalDateTime.now(), null));

        Temporal start = LocalDateTime.of(2023, 1, 1, 10, 0);
        Temporal end = LocalDateTime.of(2023, 1, 1, 12, 0);
        long secs = Duration.between(start, end).toSeconds();
        long result = formatEpochRangeElapsedSec(start, end);
        assertEquals(secs, result);

    }

    @Test
    @DisplayName("XDateTest epoc2localDate()")
    public void epoc2localDate() {
        LocalDate result = XDate.epoc2localDate(1581420629955L);
        assertNotNull(XDate.epoc2localDate(1581420629955L));
        assertTrue(result.isEqual(LocalDate.of(2020, 2, 11)));
    }

    @Test
    @DisplayName("XDateTest formatAsIso(), format as yyyy/MM/dd HH:mm:ss SSS")
    public void formatAsIso() {
        long epoc = 1581420629955L;
        String result = XDate.formatAsIso(epoc);
        assertEquals("2020/02/11 08:30:29 955", result);
    }

    @Test
    @DisplayName("XDateTest getDuration()")
    public void getDuration() {
        Duration milliseconds = XDate.getDuration(1000, TimeUnit.MILLISECONDS);
        assertEquals(Duration.ofSeconds(1), milliseconds);
        assertEquals("PT1S", milliseconds.toString());

        Duration seconds = XDate.getDuration(60, TimeUnit.SECONDS);
        assertEquals(Duration.ofMinutes(1), seconds);
        assertEquals(1, seconds.toMinutes());
        assertEquals("PT1M", seconds.toString());

        Duration minutes = XDate.getDuration(60, TimeUnit.MINUTES);
        assertEquals(Duration.ofHours(1), minutes);
        assertEquals(1, minutes.toHours());
        assertEquals("PT1H", minutes.toString());

        Duration hours = XDate.getDuration(24, TimeUnit.HOURS);
        assertEquals(Duration.ofDays(1), hours);
        assertEquals(1, hours.toDays());
        assertEquals("PT24H", hours.toString());

        var resultExceptionDays = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getDuration(24, TimeUnit.DAYS)));
        assertTrue(resultExceptionDays.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));

        var resultExceptionMicros = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getDuration(2000000, TimeUnit.MICROSECONDS)));
        assertTrue(resultExceptionMicros.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));

        var resultExceptionNanos = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getDuration(2000000, TimeUnit.NANOSECONDS)));
        assertTrue(resultExceptionNanos.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));
    }

    @Test
    @DisplayName("XDate getMillis()")
    public void getMillis() {
        long value = 100;
        long milliseconds = XDate.getMillis(value, TimeUnit.MILLISECONDS);
        assertEquals(value, milliseconds);

        long seconds = XDate.getMillis(value, TimeUnit.SECONDS);
        long secondsValue = value * 1000;
        assertEquals(secondsValue, seconds);

        long minutes = XDate.getMillis(value, TimeUnit.MINUTES);
        long minutesValue = value * 60000;
        assertEquals(minutesValue, minutes);

        long hours = XDate.getMillis(value, TimeUnit.HOURS);
        long hoursValue = value * 3600000;
        assertEquals(hoursValue, hours);

        var resultExceptionDays = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getMillis(value, TimeUnit.DAYS)));
        assertTrue(resultExceptionDays.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));

        var resultExceptionMicros = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getMillis(value, TimeUnit.MICROSECONDS)));
        assertTrue(resultExceptionMicros.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));

        var resultExceptionNanos = assertThrows(IllegalArgumentException.class,
                (() -> XDate.getMillis(value, TimeUnit.NANOSECONDS)));
        assertTrue(resultExceptionNanos.getMessage()
                .contains("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!"));

    }

    @Test
    @DisplayName("XDateTest formatOffsetToMicrosNoTz() basic cases")
    void formatOffsetToMicrosNoTz_basic() {
        assertEquals("2025-08-06T08:44:39.000000", XDate.formatOffsetToMicrosNoTz("2025-08-06T08:44:39-07:00"));
        assertEquals("2025-08-06T08:44:39.123000", XDate.formatOffsetToMicrosNoTz("2025-08-06T08:44:39.123-07:00"));
        assertEquals("2025-08-06T08:44:39.123456", XDate.formatOffsetToMicrosNoTz("2025-08-06T08:44:39.123456-07:00"));
        assertEquals("2025-08-06T08:44:39.123456", XDate.formatOffsetToMicrosNoTz("2025-08-06T08:44:39.123456789Z"));
        assertNull(XDate.formatOffsetToMicrosNoTz(null));
        assertNull(XDate.formatOffsetToMicrosNoTz("   "));
    }

    @Test
    @DisplayName("XDateTest formatOffsetToMicrosNoTz() enforces 24-hour format")
    void formatOffsetToMicrosNoTz_24h() {
        assertEquals("2025-08-06T17:05:10.000000", XDate.formatOffsetToMicrosNoTz("2025-08-06T17:05:10-07:00"));
        assertEquals("2025-08-06T23:59:59.000000", XDate.formatOffsetToMicrosNoTz("2025-08-06T23:59:59+02:00"));
        assertEquals("2025-08-06T13:00:00.000000", XDate.formatOffsetToMicrosNoTz("2025-08-06T13:00:00Z"));
    }
}

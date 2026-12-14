package com.gec.commons;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.Period;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.Temporal;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * <p>Utility class for date time manipulation and elapsed time related functions.</p>
 */
public final class XDate {

    /**
     * <p>Formatter for all date time serialization/deserialization, used by the object mapper.</p>
     */
    private static final DateTimeFormatter DTFMT_OM = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();

    /**
     * <p>Formatter for the ISO date time format.</p>
     */
    private static final String FMT_ISO = "yyyy/MM/dd HH:mm:ss SSS";
    private static final DateTimeFormatter DTFMT_ISO = DateTimeFormatter.ofPattern(FMT_ISO, Locale.US);

    /**
     * <p>Formatter for the YYYYMMDD date format.</p>
     */
    private static final String FMT_YYYYMMDD = "yyyyMMdd";
    private static final DateTimeFormatter DTFMT_YYYYMMDD = DateTimeFormatter.ofPattern(FMT_YYYYMMDD, Locale.US);

    /**
     * <p>Formatter for the YYMMDD date format.</p>
     */
    private static final String FMT_YYMMDD = "yyMMdd";
    private static final DateTimeFormatter DTFMT_YYMMDD = DateTimeFormatter.ofPattern(FMT_YYMMDD, Locale.US);

    /**
     * <p>Formatter for ISO-like datetime without timezone and with microseconds.</p>
     */
    private static final String FMT_MICROS_NO_TZ = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS";
    private static final DateTimeFormatter DTFMT_MICROS_NO_TZ = DateTimeFormatter.ofPattern(FMT_MICROS_NO_TZ, Locale.US);

    /**
     * <p>The internal time zone, used by the object mapper.</p>
     */
    private static final ZoneOffset INTERNAL_ZONE = ZoneOffset.UTC;

    /**
     * <p>The system zone id.</p>
     */
    private static final ZoneId SYSTEM_ZONE_ID = ZoneId.systemDefault();

    /**
     * <p>Private constructor.</p>
     */
    private XDate() {
        /* private constructor, should not be instantiated! */
    }

    /**
     * <p>Return the instant as string.</p>
     */
    public static String format(Instant instant) {
        return DTFMT_OM.format(instant);
    }

    /**
     * <p>Return the current instant as string.</p>
     */
    public static String curInstant() {
        return format(Instant.now());
    }

    /**
     * Converts an ISO-8601 formatted timestamp with offset to a UTC timestamp string.
     *
     * @param isoTimestamp the ISO-8601 timestamp string containing a timezone offset (e.g., 2025-08-06T08:44:39-07:00).
     * @return the timestamp string formatted in UTC; null if the input is null or blank.
     */
    public static String formatAsUtc(String isoTimestamp) {
        return DTFMT_OM.format(OffsetDateTime.parse(isoTimestamp, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant().atZone(INTERNAL_ZONE));
    }

    /**
     * <p>Format a YYMMDD date string into YYYYMMDD string.</p>
     *
     * @param yymmddDate the YYMMDD date string to format.
     * @return the date string formatted as YYYYMMDD.
     */
    public static String formatAsYYYY(String yymmddDate) {
        return DTFMT_YYYYMMDD.format(LocalDate.parse(yymmddDate, DTFMT_YYMMDD));
    }

    /**
     * <p>Receive an ISO-8601 date-time with offset (e.g., 2025-08-06T08:44:39-07:00)
     * and return the same local date-time without timezone, always with six fractional digits
     * (microseconds), e.g., 2025-08-06T08:44:39.000000.</p>
     *
     * <p>Notes:
     * - This method preserves the wall-clock time from the input and discards the timezone offset.
     * - If the input has fractional seconds with more than 6 digits, it will be truncated to 6.
     * - If it has fewer than 6, it will be right-padded with zeros to 6.</p>
     *
     * @param isoWithOffset the ISO-8601 timestamp containing a timezone offset or 'Z'.
     * @return the timestamp string without timezone and with microseconds; null if input is null/blank.
     */
    public static String formatOffsetToMicrosNoTz(String isoWithOffset) {
        if (isoWithOffset == null || isoWithOffset.isBlank()) return null;
        OffsetDateTime odt = OffsetDateTime.parse(isoWithOffset, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        LocalDateTime ldt = odt.toLocalDateTime();
        return DTFMT_MICROS_NO_TZ.format(ldt);
    }

    /**
     * <p>Return a detailed string with the complete elapsed time between two timestamps.</p>
     *
     * @param start LocalDateTime - the start timestamp.
     * @param end LocalDateTime - the end timestamp.
     * @return String - the detailed string.
     * @see <a href='https://stackoverflow.com/a/59119149/958131'>descriptive timing string</a>
     */
    public static String elapsedDetails(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null) return null;
        /*
         * if the end time-of-day is earlier than the start time-of-day,
         * the next point in time with that time-of-day is one calendar day ahead
         * (the clock "wraps around" at midnight while advancing to it)
         */
        LocalDate startT = start.toLocalDate();
        if (end.toLocalTime().isBefore(start.toLocalTime())) startT = startT.plusDays(1);
        final LocalDateTime startD = LocalDateTime.of(startT, end.toLocalTime());
        final Period p = Period.between(startD.toLocalDate(), end.toLocalDate());
        final Duration d = Duration.between(start, startD);
        final StringBuilder sb = new StringBuilder();
        if (p.getYears() > 0) sb.append(p.getYears()).append('Y');
        if (p.getMonths() > 0) sb.append(p.getMonths()).append('M');
        if (p.getDays() > 0) sb.append(p.getDays()).append('D');
        if (d.toHoursPart() > 0) sb.append(d.toHoursPart()).append('h');
        if (d.toMinutesPart() > 0) sb.append(d.toMinutesPart()).append('m');
        if (d.toSecondsPart() > 0) sb.append(d.toSecondsPart()).append('s');
        if (d.toMillisPart() > 0) sb.append(d.toMillisPart()).append('u');
        return sb.toString();
    }

    /**
     * <p>Return a detailed string with the complete elapsed time between two epoc longs.</p>
     *
     * @param startEpoc long - the start epoc.
     * @param endEpoc long - the end epoc.
     * @return String - the detailed string.
     */
    public static String elapsedDetails(long startEpoc, long endEpoc) {
        final LocalDateTime start = epoc2localDateTime(startEpoc);
        final LocalDateTime end = epoc2localDateTime(endEpoc);
        return elapsedDetails(start, end);
    }

    /**
     * <p>Return a long with the elapsed secs between two timestamps.</p>
     *
     * @param start Temporal - the start timestamp.
     * @param end Temporal - the end timestamp.
     * @return long - the elapsed secs.
     */
    public static long elapsedSecs(Temporal start, Temporal end) {
        final long secs;
        if (start == null || end == null) {
            secs = 0;
        } else {
            secs = Duration.between(start, end).toSeconds();
        }
        return secs;
    }

    /**
     * <p>Return a long with the elapsed secs between two epoc longs.</p>
     *
     * @param startEpoc long - the start epoc.
     * @param endEpoc long - the end epoc.
     * @return long - the elapsed secs.
     */
    public static long elapsedSecs(long startEpoc, long endEpoc) {
        final LocalDateTime start = epoc2localDateTime(startEpoc);
        final LocalDateTime end = epoc2localDateTime(endEpoc);
        return elapsedSecs(start, end);
    }

    /**
     * <p>Return a LocalDateTime from one epoc long using the system time zone.</p>
     * <pre>System.currentTimeMillis()</pre>
     *
     * @param epoc long - the epoc date time.
     * @return the LocalDateTime according to the epoc long.
     */
    public static LocalDateTime epoc2localDateTime(long epoc) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epoc), SYSTEM_ZONE_ID);
    }

    /**
     * <p>Return a LocalDate from one epoc long using the system time zone.</p>
     * <pre>System.currentTimeMillis()</pre>
     *
     * @param epoc long - the epoc date.
     * @return the LocalDate according to the epoc long.
     */
    public static LocalDate epoc2localDate(long epoc) {
        return Instant.ofEpochMilli(epoc).atZone(SYSTEM_ZONE_ID).toLocalDate();
    }

    /**
     * <p>Return a date time string formated according to the ISO standard (yyyy/MM/dd HH:mm:ss SSS).</p>
     *
     * @param epoc long - the epoc date time.
     * @return the formatted string.
     */
    public static String formatAsIso(long epoc) {
        return DTFMT_ISO.format(epoc2localDateTime(epoc));
    }

    /**
     * <p>Get the duration type from a value / time unit.</p>
     *
     * @param value - the value of the duration.
     * @param unit - the time unit of the duration.
     * @return the duration type.
     */
    public static Duration getDuration(long value, TimeUnit unit) {
        return switch (unit) {
            case MILLISECONDS -> Duration.ofMillis(value);
            case SECONDS -> Duration.ofSeconds(value);
            case MINUTES -> Duration.ofMinutes(value);
            case HOURS -> Duration.ofHours(value);
            default -> throw new IllegalArgumentException("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!");
        };
    }

    /**
     * <p>Get the millis from a value / time unit.</p>
     *
     * @param value - the value.
     * @param unit - the time unit of the value.
     * @return the millis.
     */
    public static long getMillis(long value, TimeUnit unit) {
        return switch (unit) {
            case MILLISECONDS -> value;
            case SECONDS -> value * 1000;
            case MINUTES -> value * 60000;
            case HOURS -> value * 3600000;
            default -> throw new IllegalArgumentException("invalid unit value, expecting: SECONDS, MINUTES and HOURS ONLY!");
        };
    }
}

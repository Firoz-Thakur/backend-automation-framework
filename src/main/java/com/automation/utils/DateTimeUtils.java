package com.automation.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * Utility class for date and time operations
 */
public class DateTimeUtils {
    private static final Logger logger = LoggerFactory.getLogger(DateTimeUtils.class);

    // Common date time patterns
    public static final String ISO_DATE_TIME_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";
    public static final String ISO_DATE_PATTERN = "yyyy-MM-dd";
    public static final String US_DATE_PATTERN = "MM/dd/yyyy";
    public static final String TIME_PATTERN = "HH:mm:ss";
    public static final String TIMESTAMP_PATTERN = "yyyy-MM-dd HH:mm:ss";

    // Common formatters
    public static final DateTimeFormatter ISO_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(ISO_DATE_TIME_PATTERN);
    public static final DateTimeFormatter ISO_DATE_FORMATTER = DateTimeFormatter.ofPattern(ISO_DATE_PATTERN);
    public static final DateTimeFormatter US_DATE_FORMATTER = DateTimeFormatter.ofPattern(US_DATE_PATTERN);
    public static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern(TIME_PATTERN);
    public static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern(TIMESTAMP_PATTERN);

    /**
     * Get current date time in UTC
     */
    public static LocalDateTime getCurrentDateTimeUTC() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    /**
     * Get current date time in specified timezone
     */
    public static LocalDateTime getCurrentDateTime(String timezone) {
        ZoneId zoneId = ZoneId.of(timezone);
        return LocalDateTime.now(zoneId);
    }

    /**
     * Format date time with default pattern
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(ISO_DATE_TIME_FORMATTER);
    }

    /**
     * Format date time with custom pattern
     */
    public static String formatDateTime(LocalDateTime dateTime, String pattern) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
            return dateTime.format(formatter);
        } catch (Exception e) {
            logger.error("Error formatting date time with pattern {}: {}", pattern, e.getMessage());
            return formatDateTime(dateTime);
        }
    }

    /**
     * Parse date time string with default pattern
     */
    public static LocalDateTime parseDateTime(String dateTimeString) {
        try {
            return LocalDateTime.parse(dateTimeString, ISO_DATE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            logger.error("Error parsing date time string {}: {}", dateTimeString, e.getMessage());
            throw new RuntimeException("Failed to parse date time", e);
        }
    }

    /**
     * Parse date time string with custom pattern
     */
    public static LocalDateTime parseDateTime(String dateTimeString, String pattern) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
            return LocalDateTime.parse(dateTimeString, formatter);
        } catch (DateTimeParseException e) {
            logger.error("Error parsing date time string {} with pattern {}: {}", 
                        dateTimeString, pattern, e.getMessage());
            throw new RuntimeException("Failed to parse date time", e);
        }
    }

    /**
     * Parse date string
     */
    public static LocalDate parseDate(String dateString, String pattern) {
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern);
            return LocalDate.parse(dateString, formatter);
        } catch (DateTimeParseException e) {
            logger.error("Error parsing date string {} with pattern {}: {}", 
                        dateString, pattern, e.getMessage());
            throw new RuntimeException("Failed to parse date", e);
        }
    }

    /**
     * Get date N days ago
     */
    public static LocalDate getDaysAgo(int days) {
        return LocalDate.now().minusDays(days);
    }

    /**
     * Get date N days from now
     */
    public static LocalDate getDaysFromNow(int days) {
        return LocalDate.now().plusDays(days);
    }

    /**
     * Get date time N hours ago
     */
    public static LocalDateTime getHoursAgo(int hours) {
        return LocalDateTime.now().minusHours(hours);
    }

    /**
     * Get date time N hours from now
     */
    public static LocalDateTime getHoursFromNow(int hours) {
        return LocalDateTime.now().plusHours(hours);
    }

    /**
     * Get date time N minutes ago
     */
    public static LocalDateTime getMinutesAgo(int minutes) {
        return LocalDateTime.now().minusMinutes(minutes);
    }

    /**
     * Get date time N minutes from now
     */
    public static LocalDateTime getMinutesFromNow(int minutes) {
        return LocalDateTime.now().plusMinutes(minutes);
    }

    /**
     * Calculate difference between two dates in days
     */
    public static long getDaysBetween(LocalDate startDate, LocalDate endDate) {
        return ChronoUnit.DAYS.between(startDate, endDate);
    }

    /**
     * Calculate difference between two date times in hours
     */
    public static long getHoursBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return ChronoUnit.HOURS.between(startDateTime, endDateTime);
    }

    /**
     * Calculate difference between two date times in minutes
     */
    public static long getMinutesBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return ChronoUnit.MINUTES.between(startDateTime, endDateTime);
    }

    /**
     * Calculate difference between two date times in seconds
     */
    public static long getSecondsBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        return ChronoUnit.SECONDS.between(startDateTime, endDateTime);
    }

    /**
     * Check if date is today
     */
    public static boolean isToday(LocalDate date) {
        return date.equals(LocalDate.now());
    }

    /**
     * Check if date is yesterday
     */
    public static boolean isYesterday(LocalDate date) {
        return date.equals(LocalDate.now().minusDays(1));
    }

    /**
     * Check if date is tomorrow
     */
    public static boolean isTomorrow(LocalDate date) {
        return date.equals(LocalDate.now().plusDays(1));
    }

    /**
     * Check if date is in the past
     */
    public static boolean isInPast(LocalDate date) {
        return date.isBefore(LocalDate.now());
    }

    /**
     * Check if date is in the future
     */
    public static boolean isInFuture(LocalDate date) {
        return date.isAfter(LocalDate.now());
    }

    /**
     * Check if date time is in the past
     */
    public static boolean isInPast(LocalDateTime dateTime) {
        return dateTime.isBefore(LocalDateTime.now());
    }

    /**
     * Check if date time is in the future
     */
    public static boolean isInFuture(LocalDateTime dateTime) {
        return dateTime.isAfter(LocalDateTime.now());
    }

    /**
     * Get start of day
     */
    public static LocalDateTime getStartOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    /**
     * Get end of day
     */
    public static LocalDateTime getEndOfDay(LocalDate date) {
        return date.atTime(23, 59, 59, 999999999);
    }

    /**
     * Get start of week (Monday)
     */
    public static LocalDate getStartOfWeek(LocalDate date) {
        return date.with(DayOfWeek.MONDAY);
    }

    /**
     * Get end of week (Sunday)
     */
    public static LocalDate getEndOfWeek(LocalDate date) {
        return date.with(DayOfWeek.SUNDAY);
    }

    /**
     * Get start of month
     */
    public static LocalDate getStartOfMonth(LocalDate date) {
        return date.withDayOfMonth(1);
    }

    /**
     * Get end of month
     */
    public static LocalDate getEndOfMonth(LocalDate date) {
        return date.withDayOfMonth(date.lengthOfMonth());
    }

    /**
     * Convert to epoch milliseconds
     */
    public static long toEpochMillis(LocalDateTime dateTime) {
        return dateTime.toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    /**
     * Convert from epoch milliseconds
     */
    public static LocalDateTime fromEpochMillis(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), ZoneOffset.UTC);
    }

    /**
     * Get current timestamp for test data
     */
    public static String getCurrentTimestampForTests() {
        return formatDateTime(getCurrentDateTimeUTC(), "yyyyMMdd_HHmmss");
    }

    /**
     * Generate random date within range
     */
    public static LocalDate getRandomDateBetween(LocalDate startDate, LocalDate endDate) {
        long daysBetween = getDaysBetween(startDate, endDate);
        long randomDays = (long) (Math.random() * daysBetween);
        return startDate.plusDays(randomDays);
    }

    /**
     * Generate random date time within range
     */
    public static LocalDateTime getRandomDateTimeBetween(LocalDateTime startDateTime, LocalDateTime endDateTime) {
        long secondsBetween = getSecondsBetween(startDateTime, endDateTime);
        long randomSeconds = (long) (Math.random() * secondsBetween);
        return startDateTime.plusSeconds(randomSeconds);
    }

    /**
     * Check if date is weekend
     */
    public static boolean isWeekend(LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        return dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY;
    }

    /**
     * Check if date is weekday
     */
    public static boolean isWeekday(LocalDate date) {
        return !isWeekend(date);
    }
}

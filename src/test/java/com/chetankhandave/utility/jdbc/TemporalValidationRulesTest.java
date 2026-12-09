package com.chetankhandave.utility.jdbc;

import org.junit.jupiter.api.Test;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Deterministic boundary tests for each temporal family. Clock-relative rules
 * use fixed clocks to avoid timing races and document zone semantics.
 */
class TemporalValidationRulesTest {

    private static final Instant NOW = Instant.parse("2024-02-29T23:30:00.123456789Z");
    private static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);

    /** Tests all strict/inclusive clock-relative rules at both sides of their reference point. */
    private static <T> void assertClockRules(T before, T equal, T after,
            ValidationRule<T> past, ValidationRule<T> pastOrPresent,
            ValidationRule<T> future, ValidationRule<T> futureOrPresent) {
        assertFalse(past.isValid(null));
        assertFalse(pastOrPresent.isValid(null));
        assertFalse(future.isValid(null));
        assertFalse(futureOrPresent.isValid(null));
        assertTrue(past.isValid(before));
        assertFalse(past.isValid(equal));
        assertFalse(past.isValid(after));
        assertTrue(pastOrPresent.isValid(before));
        assertTrue(pastOrPresent.isValid(equal));
        assertFalse(pastOrPresent.isValid(after));
        assertFalse(future.isValid(before));
        assertFalse(future.isValid(equal));
        assertTrue(future.isValid(after));
        assertFalse(futureOrPresent.isValid(before));
        assertTrue(futureOrPresent.isValid(equal));
        assertTrue(futureOrPresent.isValid(after));
    }

    /** Verifies leap-day calendar boundaries, strict versus inclusive equality, and null candidates. */
    @Test
    void localDateClockRulesShouldRespectBoundaries() {
        LocalDate equal = LocalDate.now(FIXED);
        assertClockRules(equal.minusDays(1), equal, equal.plusDays(1),
                TemporalValidationRules.pastLocalDate(FIXED),
                TemporalValidationRules.pastOrPresentLocalDate(FIXED),
                TemporalValidationRules.futureLocalDate(FIXED),
                TemporalValidationRules.futureOrPresentLocalDate(FIXED));
    }

    /** Rejects null clocks for every LocalDate clock-relative factory at construction. */
    @Test
    void localDateFactoriesShouldRejectNullClocks() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastLocalDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOrPresentLocalDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureLocalDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOrPresentLocalDate(null));
    }

    /** Verifies nanosecond wall-clock boundaries, strict versus inclusive equality, and null candidates. */
    @Test
    void localDateTimeClockRulesShouldRespectBoundaries() {
        LocalDateTime equal = LocalDateTime.now(FIXED);
        assertClockRules(equal.minusNanos(1), equal, equal.plusNanos(1),
                TemporalValidationRules.pastLocalDateTime(FIXED),
                TemporalValidationRules.pastOrPresentLocalDateTime(FIXED),
                TemporalValidationRules.futureLocalDateTime(FIXED),
                TemporalValidationRules.futureOrPresentLocalDateTime(FIXED));
    }

    /** Rejects null clocks for every LocalDateTime clock-relative factory at construction. */
    @Test
    void localDateTimeFactoriesShouldRejectNullClocks() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastLocalDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOrPresentLocalDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureLocalDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOrPresentLocalDateTime(null));
    }

    /** Verifies absolute nanosecond boundaries, strict versus inclusive equality, and null candidates. */
    @Test
    void instantClockRulesShouldRespectBoundaries() {
        Instant equal = NOW;
        assertClockRules(equal.minusNanos(1), equal, equal.plusNanos(1),
                TemporalValidationRules.pastInstant(FIXED),
                TemporalValidationRules.pastOrPresentInstant(FIXED),
                TemporalValidationRules.futureInstant(FIXED),
                TemporalValidationRules.futureOrPresentInstant(FIXED));
    }

    /** Rejects null clocks for every Instant clock-relative factory at construction. */
    @Test
    void instantFactoriesShouldRejectNullClocks() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastInstant(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOrPresentInstant(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureInstant(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOrPresentInstant(null));
    }

    /** Verifies absolute nanosecond boundaries across offsets, strict versus inclusive equality, and null candidates. */
    @Test
    void offsetDateTimeClockRulesShouldRespectBoundaries() {
        OffsetDateTime equal = NOW.atOffset(ZoneOffset.ofHoursMinutes(5, 30));
        assertClockRules(NOW.minusNanos(1).atOffset(ZoneOffset.ofHours(-4)), equal, NOW.plusNanos(1).atOffset(ZoneOffset.UTC),
                TemporalValidationRules.pastOffsetDateTime(FIXED),
                TemporalValidationRules.pastOrPresentOffsetDateTime(FIXED),
                TemporalValidationRules.futureOffsetDateTime(FIXED),
                TemporalValidationRules.futureOrPresentOffsetDateTime(FIXED));
    }

    /** Rejects null clocks for every OffsetDateTime clock-relative factory at construction. */
    @Test
    void offsetDateTimeFactoriesShouldRejectNullClocks() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOffsetDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOrPresentOffsetDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOffsetDateTime(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOrPresentOffsetDateTime(null));
    }

    /** Verifies calendar-day boundaries for JDBC Date, strict versus inclusive equality, and null candidates. */
    @Test
    void sqlDateClockRulesShouldRespectBoundaries() {
        Date equal = Date.valueOf(LocalDate.now(FIXED));
        assertClockRules(Date.valueOf(equal.toLocalDate().minusDays(1)), equal, Date.valueOf(equal.toLocalDate().plusDays(1)),
                TemporalValidationRules.pastSqlDate(FIXED),
                TemporalValidationRules.pastOrPresentSqlDate(FIXED),
                TemporalValidationRules.futureSqlDate(FIXED),
                TemporalValidationRules.futureOrPresentSqlDate(FIXED));
    }

    /** Rejects null clocks for every Date clock-relative factory at construction. */
    @Test
    void sqlDateFactoriesShouldRejectNullClocks() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastSqlDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.pastOrPresentSqlDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureSqlDate(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.futureOrPresentSqlDate(null));
    }

    /** A clock-zone change across midnight changes the local date but not the absolute instant. */
    @Test
    void localDateRulesShouldUseClockZone() {
        Clock india = Clock.fixed(NOW, ZoneId.of("Asia/Kolkata"));
        LocalDate leapDay = LocalDate.of(2024, 2, 29);
        assertFalse(TemporalValidationRules.pastLocalDate(FIXED).isValid(leapDay));
        assertTrue(TemporalValidationRules.pastLocalDate(india).isValid(leapDay));
        assertTrue(TemporalValidationRules.futureLocalDate(FIXED).isValid(leapDay.plusDays(1)));
        assertFalse(TemporalValidationRules.futureLocalDate(india).isValid(leapDay.plusDays(1)));
        assertFalse(TemporalValidationRules.pastInstant(india).isValid(NOW));
        assertTrue(TemporalValidationRules.pastOrPresentInstant(india).isValid(NOW));
    }

    /** LocalDateTime comparisons use the clock's wall time, even at a DST overlap. */
    @Test
    void localDateTimeShouldUseClockZoneAtDstOverlap() {
        Instant first = Instant.parse("2024-11-03T05:30:00Z");
        Instant second = Instant.parse("2024-11-03T06:30:00Z");
        ZoneId newYork = ZoneId.of("America/New_York");
        LocalDateTime local = LocalDateTime.of(2024, 11, 3, 1, 30);
        assertTrue(TemporalValidationRules.pastOrPresentLocalDateTime(Clock.fixed(first, newYork)).isValid(local));
        assertFalse(TemporalValidationRules.pastLocalDateTime(Clock.fixed(first, newYork)).isValid(local));
        assertFalse(TemporalValidationRules.futureLocalDateTime(Clock.fixed(second, newYork)).isValid(local));
        assertTrue(TemporalValidationRules.futureOrPresentLocalDateTime(Clock.fixed(second, newYork)).isValid(local));
        assertTrue(TemporalValidationRules.pastInstant(Clock.fixed(second, newYork)).isValid(first));
    }

    /** SQL Date fixed comparisons use calendar dates, not the mutable millisecond representation. */
    @Test
    void sqlDateComparisonsShouldSnapshotBoundary() {
        Date boundary = Date.valueOf("2024-02-29");
        Date before = Date.valueOf("2024-02-28");
        Date equal = Date.valueOf("2024-02-29");
        Date after = Date.valueOf("2024-03-01");
        ValidationRule<Date> past = TemporalValidationRules.sqlDateBefore(boundary);
        ValidationRule<Date> pastInclusive = TemporalValidationRules.sqlDateOnOrBefore(boundary);
        ValidationRule<Date> future = TemporalValidationRules.sqlDateAfter(boundary);
        ValidationRule<Date> futureInclusive = TemporalValidationRules.sqlDateOnOrAfter(boundary);
        boundary.setTime(Date.valueOf("2025-01-01").getTime());
        assertClockRules(before, equal, after, past, pastInclusive, future, futureInclusive);
    }

    /** SQL Date range snapshots both endpoints, accepts equality and rejects inverted/null bounds. */
    @Test
    void sqlDateRangeShouldSnapshotBothBounds() {
        Date lower = Date.valueOf("2024-02-28");
        Date upper = Date.valueOf("2024-03-01");
        ValidationRule<Date> rule = TemporalValidationRules.sqlDateRange(lower, upper);
        lower.setTime(Date.valueOf("2025-01-01").getTime());
        upper.setTime(Date.valueOf("2023-01-01").getTime());
        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(Date.valueOf("2024-02-27")));
        assertTrue(rule.isValid(Date.valueOf("2024-02-28")));
        assertTrue(rule.isValid(Date.valueOf("2024-02-29")));
        assertTrue(rule.isValid(Date.valueOf("2024-03-01")));
        assertFalse(rule.isValid(Date.valueOf("2024-03-02")));
        assertTrue(TemporalValidationRules.sqlDateRange(lower, lower).isValid(lower));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateRange(lower, upper));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateRange(null, upper));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateRange(lower, null));
    }

    /** OffsetDateTime fixed rules consider equivalent instants equal regardless of represented offset. */
    @Test
    void offsetComparisonsShouldIgnoreOffsetTieBreaker() {
        OffsetDateTime boundary = NOW.atOffset(ZoneOffset.UTC);
        OffsetDateTime equal = NOW.atOffset(ZoneOffset.ofHours(5));
        assertNotEquals(boundary, equal);
        assertClockRules(NOW.minusNanos(1).atOffset(ZoneOffset.ofHours(5)), equal,
                NOW.plusNanos(1).atOffset(ZoneOffset.ofHours(-5)),
                TemporalValidationRules.offsetDateTimeBefore(boundary),
                TemporalValidationRules.offsetDateTimeOnOrBefore(boundary),
                TemporalValidationRules.offsetDateTimeAfter(boundary),
                TemporalValidationRules.offsetDateTimeOnOrAfter(boundary));
    }

    /** Timeline range accepts equivalent endpoints with different offsets and rejects outside instants. */
    @Test
    void offsetDateTimeRangeShouldUseTimeline() {
        OffsetDateTime lower = NOW.atOffset(ZoneOffset.ofHours(5));
        OffsetDateTime upper = NOW.plusNanos(1).atOffset(ZoneOffset.ofHours(-5));
        ValidationRule<OffsetDateTime> rule = TemporalValidationRules.offsetDateTimeRange(lower, upper);
        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(NOW.minusNanos(1).atOffset(ZoneOffset.UTC)));
        assertTrue(rule.isValid(NOW.atOffset(ZoneOffset.UTC)));
        assertTrue(rule.isValid(NOW.plusNanos(1).atOffset(ZoneOffset.UTC)));
        assertFalse(rule.isValid(NOW.plusNanos(2).atOffset(ZoneOffset.UTC)));
        assertTrue(TemporalValidationRules.offsetDateTimeRange(lower, NOW.atOffset(ZoneOffset.UTC)).isValid(lower));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeRange(upper, lower));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeRange(null, upper));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeRange(lower, null));
    }

    /** Missing boundaries are configuration errors for every projected comparison factory. */
    @Test
    void projectedComparisonsShouldRejectNullBoundaries() {
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateBefore(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateAfter(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateOnOrBefore(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.sqlDateOnOrAfter(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeBefore(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeAfter(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeOnOrBefore(null));
        assertThrows(IllegalArgumentException.class, () -> TemporalValidationRules.offsetDateTimeOnOrAfter(null));
    }

    /** Tests default system-clock overloads with a two-day margin, avoiding fragile equality tests. */
    @Test
    void defaultLocalDateClockRulesShouldRecognizePastAndFuture() {
        LocalDate earlier = LocalDate.now().minusDays(2);
        LocalDate later = LocalDate.now().plusDays(2);
        assertTrue(TemporalValidationRules.pastLocalDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastLocalDate().isValid(later));
        assertTrue(TemporalValidationRules.pastOrPresentLocalDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOrPresentLocalDate().isValid(later));
        assertTrue(TemporalValidationRules.futureLocalDate().isValid(later));
        assertFalse(TemporalValidationRules.futureLocalDate().isValid(earlier));
        assertTrue(TemporalValidationRules.futureOrPresentLocalDate().isValid(later));
        assertFalse(TemporalValidationRules.futureOrPresentLocalDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastLocalDate().isValid(null));
        assertFalse(TemporalValidationRules.pastOrPresentLocalDate().isValid(null));
        assertFalse(TemporalValidationRules.futureLocalDate().isValid(null));
        assertFalse(TemporalValidationRules.futureOrPresentLocalDate().isValid(null));
    }

    /** Tests default system-clock overloads with a two-day margin, avoiding fragile equality tests. */
    @Test
    void defaultLocalDateTimeClockRulesShouldRecognizePastAndFuture() {
        LocalDateTime earlier = LocalDateTime.now().minusDays(2);
        LocalDateTime later = LocalDateTime.now().plusDays(2);
        assertTrue(TemporalValidationRules.pastLocalDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastLocalDateTime().isValid(later));
        assertTrue(TemporalValidationRules.pastOrPresentLocalDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOrPresentLocalDateTime().isValid(later));
        assertTrue(TemporalValidationRules.futureLocalDateTime().isValid(later));
        assertFalse(TemporalValidationRules.futureLocalDateTime().isValid(earlier));
        assertTrue(TemporalValidationRules.futureOrPresentLocalDateTime().isValid(later));
        assertFalse(TemporalValidationRules.futureOrPresentLocalDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastLocalDateTime().isValid(null));
        assertFalse(TemporalValidationRules.pastOrPresentLocalDateTime().isValid(null));
        assertFalse(TemporalValidationRules.futureLocalDateTime().isValid(null));
        assertFalse(TemporalValidationRules.futureOrPresentLocalDateTime().isValid(null));
    }

    /** Tests default system-clock overloads with a two-day margin, avoiding fragile equality tests. */
    @Test
    void defaultInstantClockRulesShouldRecognizePastAndFuture() {
        Instant earlier = Instant.now().minusSeconds(172800);
        Instant later = Instant.now().plusSeconds(172800);
        assertTrue(TemporalValidationRules.pastInstant().isValid(earlier));
        assertFalse(TemporalValidationRules.pastInstant().isValid(later));
        assertTrue(TemporalValidationRules.pastOrPresentInstant().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOrPresentInstant().isValid(later));
        assertTrue(TemporalValidationRules.futureInstant().isValid(later));
        assertFalse(TemporalValidationRules.futureInstant().isValid(earlier));
        assertTrue(TemporalValidationRules.futureOrPresentInstant().isValid(later));
        assertFalse(TemporalValidationRules.futureOrPresentInstant().isValid(earlier));
        assertFalse(TemporalValidationRules.pastInstant().isValid(null));
        assertFalse(TemporalValidationRules.pastOrPresentInstant().isValid(null));
        assertFalse(TemporalValidationRules.futureInstant().isValid(null));
        assertFalse(TemporalValidationRules.futureOrPresentInstant().isValid(null));
    }

    /** Tests default system-clock overloads with a two-day margin, avoiding fragile equality tests. */
    @Test
    void defaultOffsetDateTimeClockRulesShouldRecognizePastAndFuture() {
        OffsetDateTime earlier = OffsetDateTime.now().minusDays(2);
        OffsetDateTime later = OffsetDateTime.now().plusDays(2);
        assertTrue(TemporalValidationRules.pastOffsetDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOffsetDateTime().isValid(later));
        assertTrue(TemporalValidationRules.pastOrPresentOffsetDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOrPresentOffsetDateTime().isValid(later));
        assertTrue(TemporalValidationRules.futureOffsetDateTime().isValid(later));
        assertFalse(TemporalValidationRules.futureOffsetDateTime().isValid(earlier));
        assertTrue(TemporalValidationRules.futureOrPresentOffsetDateTime().isValid(later));
        assertFalse(TemporalValidationRules.futureOrPresentOffsetDateTime().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOffsetDateTime().isValid(null));
        assertFalse(TemporalValidationRules.pastOrPresentOffsetDateTime().isValid(null));
        assertFalse(TemporalValidationRules.futureOffsetDateTime().isValid(null));
        assertFalse(TemporalValidationRules.futureOrPresentOffsetDateTime().isValid(null));
    }

    /** Tests default system-clock overloads with a two-day margin, avoiding fragile equality tests. */
    @Test
    void defaultSqlDateClockRulesShouldRecognizePastAndFuture() {
        Date earlier = Date.valueOf(LocalDate.now().minusDays(2));
        Date later = Date.valueOf(LocalDate.now().plusDays(2));
        assertTrue(TemporalValidationRules.pastSqlDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastSqlDate().isValid(later));
        assertTrue(TemporalValidationRules.pastOrPresentSqlDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastOrPresentSqlDate().isValid(later));
        assertTrue(TemporalValidationRules.futureSqlDate().isValid(later));
        assertFalse(TemporalValidationRules.futureSqlDate().isValid(earlier));
        assertTrue(TemporalValidationRules.futureOrPresentSqlDate().isValid(later));
        assertFalse(TemporalValidationRules.futureOrPresentSqlDate().isValid(earlier));
        assertFalse(TemporalValidationRules.pastSqlDate().isValid(null));
        assertFalse(TemporalValidationRules.pastOrPresentSqlDate().isValid(null));
        assertFalse(TemporalValidationRules.futureSqlDate().isValid(null));
        assertFalse(TemporalValidationRules.futureOrPresentSqlDate().isValid(null));
    }
}

package com.chetankhandave.utility.jdbc;

import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.function.Function;
import java.util.function.IntPredicate;

/**
 * Temporal rules for date-only, local date/time and absolute-instant semantics.
 * All factories reject null candidates safely and invalid configuration eagerly.
 * Generic natural-order rules remain available in {@link ValidationRules}.
 *
 * <p>For local types, the clock zone defines the current local date/time.
 * For Instant and OffsetDateTime, comparisons use the timeline, independent
 * of zone or offset. java.sql.Date is interpreted using toLocalDate(), whose
 * conversion follows JDBC Date's JVM-default-zone representation; use a stable
 * JVM default zone, or prefer LocalDate at application boundaries.</p>
 *
 * <p>Clock-relative rules evaluate the current time for each non-null candidate.
 * Supply a fixed clock for deterministic tests. Caller-provided clocks must
 * follow the Clock thread-safety contract.</p>
 */
public final class TemporalValidationRules {

    private TemporalValidationRules() {
        // Factory class.
    }

    /**
     * Accepts a LocalDate strictly in the past, comparing its calendar date in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDate> pastLocalDate() {
        return pastLocalDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDate strictly in the past relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDate> pastLocalDate(Clock clock) {
        return relative(clock, value -> value, LocalDate::now,
                comparison -> comparison < 0, "must be strictly in the past");
    }

    /**
     * Accepts a LocalDate in the past or present, comparing its calendar date in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDate> pastOrPresentLocalDate() {
        return pastOrPresentLocalDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDate in the past or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDate> pastOrPresentLocalDate(Clock clock) {
        return relative(clock, value -> value, LocalDate::now,
                comparison -> comparison <= 0, "must be in the past or present");
    }

    /**
     * Accepts a LocalDate strictly in the future, comparing its calendar date in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDate> futureLocalDate() {
        return futureLocalDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDate strictly in the future relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDate> futureLocalDate(Clock clock) {
        return relative(clock, value -> value, LocalDate::now,
                comparison -> comparison > 0, "must be strictly in the future");
    }

    /**
     * Accepts a LocalDate in the future or present, comparing its calendar date in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDate> futureOrPresentLocalDate() {
        return futureOrPresentLocalDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDate in the future or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDate> futureOrPresentLocalDate(Clock clock) {
        return relative(clock, value -> value, LocalDate::now,
                comparison -> comparison >= 0, "must be in the future or present");
    }

    /**
     * Accepts a LocalDateTime strictly in the past, comparing its local wall-clock date and time in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDateTime> pastLocalDateTime() {
        return pastLocalDateTime(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDateTime strictly in the past relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing local wall-clock date and time in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDateTime> pastLocalDateTime(Clock clock) {
        return relative(clock, value -> value, LocalDateTime::now,
                comparison -> comparison < 0, "must be strictly in the past");
    }

    /**
     * Accepts a LocalDateTime in the past or present, comparing its local wall-clock date and time in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDateTime> pastOrPresentLocalDateTime() {
        return pastOrPresentLocalDateTime(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDateTime in the past or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing local wall-clock date and time in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDateTime> pastOrPresentLocalDateTime(Clock clock) {
        return relative(clock, value -> value, LocalDateTime::now,
                comparison -> comparison <= 0, "must be in the past or present");
    }

    /**
     * Accepts a LocalDateTime strictly in the future, comparing its local wall-clock date and time in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDateTime> futureLocalDateTime() {
        return futureLocalDateTime(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDateTime strictly in the future relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing local wall-clock date and time in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDateTime> futureLocalDateTime(Clock clock) {
        return relative(clock, value -> value, LocalDateTime::now,
                comparison -> comparison > 0, "must be strictly in the future");
    }

    /**
     * Accepts a LocalDateTime in the future or present, comparing its local wall-clock date and time in the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<LocalDateTime> futureOrPresentLocalDateTime() {
        return futureOrPresentLocalDateTime(Clock.systemDefaultZone());
    }

    /**
     * Accepts a LocalDateTime in the future or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing local wall-clock date and time in the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<LocalDateTime> futureOrPresentLocalDateTime(Clock clock) {
        return relative(clock, value -> value, LocalDateTime::now,
                comparison -> comparison >= 0, "must be in the future or present");
    }

    /**
     * Accepts a Instant strictly in the past, comparing its absolute instant.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<Instant> pastInstant() {
        return pastInstant(Clock.systemUTC());
    }

    /**
     * Accepts a Instant strictly in the past relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Instant> pastInstant(Clock clock) {
        return relative(clock, value -> value, Clock::instant,
                comparison -> comparison < 0, "must be strictly in the past");
    }

    /**
     * Accepts a Instant in the past or present, comparing its absolute instant.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<Instant> pastOrPresentInstant() {
        return pastOrPresentInstant(Clock.systemUTC());
    }

    /**
     * Accepts a Instant in the past or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Instant> pastOrPresentInstant(Clock clock) {
        return relative(clock, value -> value, Clock::instant,
                comparison -> comparison <= 0, "must be in the past or present");
    }

    /**
     * Accepts a Instant strictly in the future, comparing its absolute instant.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<Instant> futureInstant() {
        return futureInstant(Clock.systemUTC());
    }

    /**
     * Accepts a Instant strictly in the future relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Instant> futureInstant(Clock clock) {
        return relative(clock, value -> value, Clock::instant,
                comparison -> comparison > 0, "must be strictly in the future");
    }

    /**
     * Accepts a Instant in the future or present, comparing its absolute instant.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<Instant> futureOrPresentInstant() {
        return futureOrPresentInstant(Clock.systemUTC());
    }

    /**
     * Accepts a Instant in the future or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Instant> futureOrPresentInstant(Clock clock) {
        return relative(clock, value -> value, Clock::instant,
                comparison -> comparison >= 0, "must be in the future or present");
    }

    /**
     * Accepts a OffsetDateTime strictly in the past, comparing its absolute instant, ignoring offset differences.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<OffsetDateTime> pastOffsetDateTime() {
        return pastOffsetDateTime(Clock.systemUTC());
    }

    /**
     * Accepts a OffsetDateTime strictly in the past relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant, ignoring offset differences
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<OffsetDateTime> pastOffsetDateTime(Clock clock) {
        return relative(clock, OffsetDateTime::toInstant, Clock::instant,
                comparison -> comparison < 0, "must be strictly in the past");
    }

    /**
     * Accepts a OffsetDateTime in the past or present, comparing its absolute instant, ignoring offset differences.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<OffsetDateTime> pastOrPresentOffsetDateTime() {
        return pastOrPresentOffsetDateTime(Clock.systemUTC());
    }

    /**
     * Accepts a OffsetDateTime in the past or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant, ignoring offset differences
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<OffsetDateTime> pastOrPresentOffsetDateTime(Clock clock) {
        return relative(clock, OffsetDateTime::toInstant, Clock::instant,
                comparison -> comparison <= 0, "must be in the past or present");
    }

    /**
     * Accepts a OffsetDateTime strictly in the future, comparing its absolute instant, ignoring offset differences.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<OffsetDateTime> futureOffsetDateTime() {
        return futureOffsetDateTime(Clock.systemUTC());
    }

    /**
     * Accepts a OffsetDateTime strictly in the future relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant, ignoring offset differences
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<OffsetDateTime> futureOffsetDateTime(Clock clock) {
        return relative(clock, OffsetDateTime::toInstant, Clock::instant,
                comparison -> comparison > 0, "must be strictly in the future");
    }

    /**
     * Accepts a OffsetDateTime in the future or present, comparing its absolute instant, ignoring offset differences.
     * @return null-safe rule using the system UTC clock
     */
    public static ValidationRule<OffsetDateTime> futureOrPresentOffsetDateTime() {
        return futureOrPresentOffsetDateTime(Clock.systemUTC());
    }

    /**
     * Accepts a OffsetDateTime in the future or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing absolute instant, ignoring offset differences
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<OffsetDateTime> futureOrPresentOffsetDateTime(Clock clock) {
        return relative(clock, OffsetDateTime::toInstant, Clock::instant,
                comparison -> comparison >= 0, "must be in the future or present");
    }

    /**
     * Accepts a Date strictly in the past, comparing its calendar date using JDBC Date conversion and the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<Date> pastSqlDate() {
        return pastSqlDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a Date strictly in the past relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date using JDBC Date conversion and the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Date> pastSqlDate(Clock clock) {
        return relative(clock, Date::toLocalDate, LocalDate::now,
                comparison -> comparison < 0, "must be strictly in the past");
    }

    /**
     * Accepts a Date in the past or present, comparing its calendar date using JDBC Date conversion and the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<Date> pastOrPresentSqlDate() {
        return pastOrPresentSqlDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a Date in the past or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date using JDBC Date conversion and the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Date> pastOrPresentSqlDate(Clock clock) {
        return relative(clock, Date::toLocalDate, LocalDate::now,
                comparison -> comparison <= 0, "must be in the past or present");
    }

    /**
     * Accepts a Date strictly in the future, comparing its calendar date using JDBC Date conversion and the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<Date> futureSqlDate() {
        return futureSqlDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a Date strictly in the future relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date using JDBC Date conversion and the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Date> futureSqlDate(Clock clock) {
        return relative(clock, Date::toLocalDate, LocalDate::now,
                comparison -> comparison > 0, "must be strictly in the future");
    }

    /**
     * Accepts a Date in the future or present, comparing its calendar date using JDBC Date conversion and the clock zone.
     * @return null-safe rule using the system default-zone clock
     */
    public static ValidationRule<Date> futureOrPresentSqlDate() {
        return futureOrPresentSqlDate(Clock.systemDefaultZone());
    }

    /**
     * Accepts a Date in the future or present relative to the supplied clock.
     * @param clock time source; evaluated for every non-null candidate
     * @return null-safe rule comparing calendar date using JDBC Date conversion and the clock zone
     * @throws IllegalArgumentException if clock is null
     */
    public static ValidationRule<Date> futureOrPresentSqlDate(Clock clock) {
        return relative(clock, Date::toLocalDate, LocalDate::now,
                comparison -> comparison >= 0, "must be in the future or present");
    }

    /**
     * Requires a Date strictly before the configured boundary (calendar date, with mutable boundaries snapshotted).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<Date> sqlDateBefore(Date boundary) {
        return fixed(boundary, Date::toLocalDate,
                comparison -> comparison < 0, "must be strictly before ");
    }

    /**
     * Requires a Date strictly after the configured boundary (calendar date, with mutable boundaries snapshotted).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<Date> sqlDateAfter(Date boundary) {
        return fixed(boundary, Date::toLocalDate,
                comparison -> comparison > 0, "must be strictly after ");
    }

    /**
     * Requires a Date on or before the configured boundary (calendar date, with mutable boundaries snapshotted).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<Date> sqlDateOnOrBefore(Date boundary) {
        return fixed(boundary, Date::toLocalDate,
                comparison -> comparison <= 0, "must be on or before ");
    }

    /**
     * Requires a Date on or after the configured boundary (calendar date, with mutable boundaries snapshotted).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<Date> sqlDateOnOrAfter(Date boundary) {
        return fixed(boundary, Date::toLocalDate,
                comparison -> comparison >= 0, "must be on or after ");
    }

    /**
     * Requires a Date within an inclusive range (calendar date, with mutable boundaries snapshotted).
     * Equal endpoints are permitted.
     * @param minimum lower bound
     * @param maximum upper bound
     * @return null-safe temporal range rule
     * @throws IllegalArgumentException if either bound is null or the range is inverted
     */
    public static ValidationRule<Date> sqlDateRange(Date minimum, Date maximum) {
        return projectedRange(minimum, maximum, Date::toLocalDate);
    }

    /**
     * Requires a OffsetDateTime strictly before the configured boundary (absolute instant, ignoring offsets).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<OffsetDateTime> offsetDateTimeBefore(OffsetDateTime boundary) {
        return fixed(boundary, OffsetDateTime::toInstant,
                comparison -> comparison < 0, "must be strictly before ");
    }

    /**
     * Requires a OffsetDateTime strictly after the configured boundary (absolute instant, ignoring offsets).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<OffsetDateTime> offsetDateTimeAfter(OffsetDateTime boundary) {
        return fixed(boundary, OffsetDateTime::toInstant,
                comparison -> comparison > 0, "must be strictly after ");
    }

    /**
     * Requires a OffsetDateTime on or before the configured boundary (absolute instant, ignoring offsets).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<OffsetDateTime> offsetDateTimeOnOrBefore(OffsetDateTime boundary) {
        return fixed(boundary, OffsetDateTime::toInstant,
                comparison -> comparison <= 0, "must be on or before ");
    }

    /**
     * Requires a OffsetDateTime on or after the configured boundary (absolute instant, ignoring offsets).
     * @param boundary comparison boundary
     * @return null-safe temporal comparison rule
     * @throws IllegalArgumentException if boundary is null
     */
    public static ValidationRule<OffsetDateTime> offsetDateTimeOnOrAfter(OffsetDateTime boundary) {
        return fixed(boundary, OffsetDateTime::toInstant,
                comparison -> comparison >= 0, "must be on or after ");
    }

    /**
     * Requires a OffsetDateTime within an inclusive range (absolute instant, ignoring offsets).
     * Equal endpoints are permitted.
     * @param minimum lower bound
     * @param maximum upper bound
     * @return null-safe temporal range rule
     * @throws IllegalArgumentException if either bound is null or the range is inverted
     */
    public static ValidationRule<OffsetDateTime> offsetDateTimeRange(OffsetDateTime minimum, OffsetDateTime maximum) {
        return projectedRange(minimum, maximum, OffsetDateTime::toInstant);
    }

    /** Captures an immutable temporal key and reuses one comparison strategy. */
    private static <T, K extends Comparable<? super K>> ValidationRule<T> fixed(
            T boundary, Function<T, K> key, IntPredicate condition, String message) {
        ValueValidationSupport.requireBound(boundary);
        final K snapshot = key.apply(boundary);
        return new ValidationRule<>(value -> value != null
                && condition.test(key.apply(value).compareTo(snapshot)), message + snapshot);
    }

    /** Captures both immutable keys; evaluates the candidate key only once. */
    private static <T, K extends Comparable<? super K>> ValidationRule<T> projectedRange(
            T minimum, T maximum, Function<T, K> key) {
        ValueValidationSupport.requireBound(minimum);
        ValueValidationSupport.requireBound(maximum);
        final K lower = key.apply(minimum);
        final K upper = key.apply(maximum);
        final ValidationRule<K> rule = ValidationRules.range(lower, upper);
        return new ValidationRule<>(value -> value != null && rule.isValid(key.apply(value)),
                rule.getMessage());
    }

    /** Compares a projected candidate with a fresh clock-derived key using one shared strategy. */
    private static <T, K extends Comparable<? super K>> ValidationRule<T> relative(
            Clock clock, Function<T, K> key, Function<Clock, K> current,
            IntPredicate condition, String message) {
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }
        return new ValidationRule<>(value -> value != null
                && condition.test(key.apply(value).compareTo(current.apply(clock))), message);
    }
}

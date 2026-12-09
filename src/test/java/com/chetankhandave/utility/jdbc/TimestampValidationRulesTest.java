package com.chetankhandave.utility.jdbc;

import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests timestamp rules independently of JDBC, using nanosecond boundaries
 * and fixed clocks so equality and time-sensitive cases are deterministic.
 */
class TimestampValidationRulesTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00.123456789Z");
    private static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);

    /** Creates a new mutable JDBC value for an instant without sharing fixtures. */
    private static Timestamp timestamp(Instant instant) {
        return Timestamp.from(instant);
    }

    /**
     * Verifies timestampBefore accepts values strictly before the configured boundary.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void timestampBeforeShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampBefore(timestamp(NOW));

        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW)));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies timestampAfter accepts values strictly after the configured boundary.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void timestampAfterShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampAfter(timestamp(NOW));

        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies timestampOnOrBefore accepts values before or exactly at the configured boundary.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void timestampOnOrBeforeShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampOnOrBefore(timestamp(NOW));

        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies timestampOnOrAfter accepts values after or exactly at the configured boundary.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void timestampOnOrAfterShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampOnOrAfter(timestamp(NOW));

        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies pastTimestamp accepts values strictly before the fixed current instant.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void pastTimestampShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.pastTimestamp(FIXED);

        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW)));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies pastOrPresentTimestamp accepts values before or exactly at the fixed current instant.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void pastOrPresentTimestampShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.pastOrPresentTimestamp(FIXED);

        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies futureTimestamp accepts values strictly after the fixed current instant.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void futureTimestampShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.futureTimestamp(FIXED);

        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /**
     * Verifies futureOrPresentTimestamp accepts values after or exactly at the fixed current instant.
     * Null, equality, and a one-nanosecond difference on either side are covered.
     */
    @Test
    void futureOrPresentTimestampShouldRespectNanosecondBoundaryAndRejectNull() {
        ValidationRule<Timestamp> rule = ValidationRules.futureOrPresentTimestamp(FIXED);

        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /** Ensures both endpoints and an interior value are accepted, but adjacent outsiders and null are rejected. */
    @Test
    void timestampRangeShouldBeInclusiveAtNanosecondPrecision() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(
                timestamp(NOW), timestamp(NOW.plusNanos(2)));

        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(1))));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(2))));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(3))));
    }

    /** Equal endpoints form a valid singleton interval rather than an invalid configuration. */
    @Test
    void timestampRangeShouldAcceptOnlyExactInstantWhenBoundsAreEqual() {
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(timestamp(NOW), timestamp(NOW));
        assertTrue(rule.isValid(timestamp(NOW)));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(1))));
    }

    /** Inverted bounds must fail during rule creation, even when only one nanosecond apart. */
    @Test
    void timestampRangeShouldRejectInvertedBounds() {
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampRange(
                timestamp(NOW.plusNanos(1)), timestamp(NOW)));
    }

    /** Verifies each fixed comparison rejects a missing boundary as invalid configuration. */
    @Test
    void comparisonFactoriesShouldRejectNullBoundary() {
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampBefore(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampAfter(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampOnOrBefore(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampOnOrAfter(null));
    }

    /** Verifies missing lower, upper, or both range endpoints are rejected at construction. */
    @Test
    void timestampRangeShouldRejectNullBounds() {
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampRange(null, timestamp(NOW)));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampRange(timestamp(NOW), null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.timestampRange(null, null));
    }

    /** Every time-dependent factory rejects a missing time source at construction. */
    @Test
    void clockFactoriesShouldRejectNullClock() {
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.pastTimestamp(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.pastOrPresentTimestamp(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.futureTimestamp(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.futureOrPresentTimestamp(null));
    }

    /** Mutating the caller's boundary cannot change any already-created comparison rule. */
    @Test
    void comparisonRulesShouldSnapshotMutableBoundary() {
        Timestamp boundary = timestamp(NOW);
        ValidationRule<Timestamp> before = ValidationRules.timestampBefore(boundary);
        ValidationRule<Timestamp> after = ValidationRules.timestampAfter(boundary);
        ValidationRule<Timestamp> onOrBefore = ValidationRules.timestampOnOrBefore(boundary);
        ValidationRule<Timestamp> onOrAfter = ValidationRules.timestampOnOrAfter(boundary);

        boundary.setNanos(0);
        boundary.setTime(boundary.getTime() + 10000);

        assertTrue(before.isValid(timestamp(NOW.minusNanos(1))));
        assertTrue(after.isValid(timestamp(NOW.plusNanos(1))));
        assertTrue(onOrBefore.isValid(timestamp(NOW)));
        assertTrue(onOrAfter.isValid(timestamp(NOW)));
        assertFalse(before.isValid(timestamp(NOW)));
        assertFalse(after.isValid(timestamp(NOW)));
    }

    /** Both mutable range endpoints are snapshotted before the caller changes them. */
    @Test
    void timestampRangeShouldSnapshotBothBounds() {
        Timestamp lower = timestamp(NOW);
        Timestamp upper = timestamp(NOW.plusNanos(2));
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(lower, upper);

        lower.setTime(lower.getTime() + 10000);
        upper.setNanos(0);

        assertTrue(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW.plusNanos(2))));
        assertFalse(rule.isValid(timestamp(NOW.minusNanos(1))));
        assertFalse(rule.isValid(timestamp(NOW.plusNanos(3))));
    }

    /** A pre-epoch range must preserve ordering across the Unix epoch and fractional seconds. */
    @Test
    void timestampRangeShouldSupportDatesBeforeEpoch() {
        Instant lower = Instant.EPOCH.minusNanos(2);
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(timestamp(lower), timestamp(Instant.EPOCH));
        assertFalse(rule.isValid(timestamp(lower.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(lower)));
        assertTrue(rule.isValid(timestamp(Instant.EPOCH.minusNanos(1))));
        assertTrue(rule.isValid(timestamp(Instant.EPOCH)));
        assertFalse(rule.isValid(timestamp(Instant.EPOCH.plusNanos(1))));
    }

    /** A reused rule reads the clock at validation time, once per non-null input. */
    @Test
    void reusedClockRuleShouldObserveTimeChangesWithoutReadingClockForNull() {
        Clock clock = mock(Clock.class);
        ValidationRule<Timestamp> rule = ValidationRules.pastTimestamp(clock);
        verifyNoInteractions(clock);
        assertFalse(rule.isValid(null));
        verifyNoInteractions(clock);

        when(clock.instant()).thenReturn(NOW, NOW.plusNanos(1));
        assertFalse(rule.isValid(timestamp(NOW)));
        assertTrue(rule.isValid(timestamp(NOW)));
        verify(clock, times(2)).instant();
        verifyNoMoreInteractions(clock);
    }

    /** Clock zone does not affect comparison because Timestamp and Clock both supply instants. */
    @Test
    void clockRelativeRulesShouldCompareInstantsRegardlessOfZone() {
        Clock indiaClock = Clock.fixed(NOW, ZoneId.of("Asia/Kolkata"));
        assertTrue(ValidationRules.pastOrPresentTimestamp(indiaClock).isValid(timestamp(NOW)));
        assertTrue(ValidationRules.futureOrPresentTimestamp(indiaClock).isValid(timestamp(NOW)));
        assertFalse(ValidationRules.pastTimestamp(indiaClock).isValid(timestamp(NOW)));
        assertFalse(ValidationRules.futureTimestamp(indiaClock).isValid(timestamp(NOW)));
    }

    /** Convenience overloads use the system clock; large margins avoid timing-sensitive equality assertions. */
    @Test
    void defaultClockOverloadsShouldValidatePastAndFuture() {
        Instant now = Instant.now();
        Timestamp past = timestamp(now.minusSeconds(86400));
        Timestamp future = timestamp(now.plusSeconds(86400));
        assertTrue(ValidationRules.pastTimestamp().isValid(past));
        assertFalse(ValidationRules.pastTimestamp().isValid(future));
        assertTrue(ValidationRules.pastOrPresentTimestamp().isValid(past));
        assertFalse(ValidationRules.pastOrPresentTimestamp().isValid(future));
        assertTrue(ValidationRules.futureTimestamp().isValid(future));
        assertFalse(ValidationRules.futureTimestamp().isValid(past));
        assertTrue(ValidationRules.futureOrPresentTimestamp().isValid(future));
        assertFalse(ValidationRules.futureOrPresentTimestamp().isValid(past));
        assertFalse(ValidationRules.pastTimestamp().isValid(null));
        assertFalse(ValidationRules.pastOrPresentTimestamp().isValid(null));
        assertFalse(ValidationRules.futureTimestamp().isValid(null));
        assertFalse(ValidationRules.futureOrPresentTimestamp().isValid(null));
    }

    /** Error messages identify the comparison and retain the exact configured instant. */
    @Test
    void timestampRulesShouldDescribeValidationConstraint() {
        assertEquals("must be strictly before " + NOW,
                ValidationRules.timestampBefore(timestamp(NOW)).getMessage());
        assertEquals("must be between " + NOW + " and " + NOW + " (inclusive)",
                ValidationRules.timestampRange(timestamp(NOW), timestamp(NOW)).getMessage());
        assertEquals("must be strictly in the future", ValidationRules.futureTimestamp(FIXED).getMessage());
    }

    /** notNull is type-generic and rejects only null, not empty strings, zero, or epoch timestamps. */
    @Test
    void notNullShouldWorkForAnyJavaType() {
        ValidationRule<Timestamp> timestampRule = ValidationRules.notNull();
        assertFalse(timestampRule.isValid(null));
        assertTrue(timestampRule.isValid(timestamp(Instant.EPOCH)));
        assertFalse(ValidationRules.<String>notNull().isValid(null));
        assertTrue(ValidationRules.<String>notNull().isValid(""));
        assertFalse(ValidationRules.<Integer>notNull().isValid(null));
        assertTrue(ValidationRules.<Integer>notNull().isValid(0));
        assertTrue(ValidationRules.notNull().isValid(new Object()));
        assertEquals("must not be null", timestampRule.getMessage());
    }
}

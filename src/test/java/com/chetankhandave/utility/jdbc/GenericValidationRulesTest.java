package com.chetankhandave.utility.jdbc;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises generic comparison strategies and specialized rules independently
 * of JDBC, including precision-sensitive and invalid configuration cases.
 */
class GenericValidationRulesTest {

    /** Natural range includes both endpoints and rejects adjacent outsiders and null. */
    @Test
    void integerRangeShouldBeInclusive() {
        ValidationRule<Integer> rule = ValidationRules.range(10, 20);
        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(9));
        assertTrue(rule.isValid(10));
        assertTrue(rule.isValid(15));
        assertTrue(rule.isValid(20));
        assertFalse(rule.isValid(21));
    }

    /** Range handles equal bounds and long extremes without arithmetic overflow. */
    @Test
    void rangeShouldSupportSingletonAndLongExtremes() {
        ValidationRule<Long> all = ValidationRules.range(Long.MIN_VALUE, Long.MAX_VALUE);
        assertTrue(all.isValid(Long.MIN_VALUE));
        assertTrue(all.isValid(Long.MAX_VALUE));
        ValidationRule<Long> singleton = ValidationRules.range(Long.MAX_VALUE, Long.MAX_VALUE);
        assertTrue(singleton.isValid(Long.MAX_VALUE));
        assertFalse(singleton.isValid(Long.MAX_VALUE - 1));
    }

    /** BigInteger ordering is exact even beyond all primitive integer ranges. */
    @Test
    void rangeShouldCompareArbitrarilyLargeIntegers() {
        BigInteger min = BigInteger.ONE.shiftLeft(200);
        ValidationRule<BigInteger> rule = ValidationRules.range(min, min.add(BigInteger.TEN));
        assertTrue(rule.isValid(min));
        assertTrue(rule.isValid(min.add(BigInteger.ONE)));
        assertFalse(rule.isValid(min.subtract(BigInteger.ONE)));
        assertFalse(rule.isValid(min.add(BigInteger.valueOf(11))));
    }

    /** BigDecimal natural ordering compares numerical value, not representation or scale. */
    @Test
    void rangeShouldIgnoreBigDecimalScale() {
        ValidationRule<BigDecimal> rule = ValidationRules.range(
                new BigDecimal("1.20"), new BigDecimal("1.30"));
        assertTrue(rule.isValid(new BigDecimal("1.20000")));
        assertTrue(rule.isValid(new BigDecimal("1.3")));
        assertFalse(rule.isValid(new BigDecimal("1.199999999999999999999")));
        assertFalse(rule.isValid(new BigDecimal("1.300000000000000000001")));
    }

    /** Comparable java.time types use the same generic API with their native ordering. */
    @Test
    void genericRangeShouldSupportImmutableTemporalTypes() {
        LocalDate date = LocalDate.of(2024, 2, 29);
        assertTrue(ValidationRules.range(date.minusDays(1), date).isValid(date));
        assertFalse(ValidationRules.range(date, date).isValid(date.plusDays(1)));
        LocalDateTime time = date.atStartOfDay();
        assertTrue(ValidationRules.range(time, time.plusNanos(1)).isValid(time.plusNanos(1)));
        assertFalse(ValidationRules.range(time, time).isValid(time.minusNanos(1)));
        assertTrue(ValidationRules.range(Instant.EPOCH, Instant.EPOCH.plusNanos(1))
                .isValid(Instant.EPOCH.plusNanos(1)));
    }

    /** String and enum values are also comparable without numeric conversion. */
    @Test
    void rangeShouldSupportStringsAndEnums() {
        assertTrue(ValidationRules.range("A", "C").isValid("B"));
        assertFalse(ValidationRules.range("A", "C").isValid("a"));
        assertTrue(ValidationRules.range(Priority.LOW, Priority.HIGH).isValid(Priority.NORMAL));
        assertFalse(ValidationRules.range(Priority.LOW, Priority.NORMAL).isValid(Priority.HIGH));
    }

    private enum Priority { LOW, NORMAL, HIGH }

    /** A supplied comparator supports non-Comparable domain values and custom ordering. */
    @Test
    void comparatorShouldSupportDomainObjectsAndReverseOrdering() {
        Comparator<StringBuilder> byLength = Comparator.comparingInt(StringBuilder::length);
        ValidationRule<StringBuilder> rule = ValidationRules.range(
                new StringBuilder("a"), new StringBuilder("abc"), byLength);
        assertTrue(rule.isValid(new StringBuilder("xy")));
        assertFalse(rule.isValid(new StringBuilder("abcd")));
        assertFalse(rule.isValid(null));
        assertTrue(ValidationRules.range(10, 1, Comparator.reverseOrder()).isValid(5));
        assertTrue(ValidationRules.greaterThan(5, Comparator.<Integer>reverseOrder()).isValid(4));
        assertFalse(ValidationRules.greaterThan(5, Comparator.<Integer>reverseOrder()).isValid(6));
    }

    /** Invalid configuration fails at construction rather than silently accepting candidates. */
    @Test
    void comparisonFactoriesShouldRejectInvalidBoundsAndComparator() {
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(2, 1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(null, 1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(1, null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(1, 2, null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(1, 2, Comparator.reverseOrder()));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.<Integer>greaterThan(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.<Integer>lessThan(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.<Integer>atLeast(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.<Integer>atMost(null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.greaterThan(1, null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.lessThan(1, null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.atLeast(1, null));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.atMost(1, null));
    }

    /** Verifies greaterThan ordering below, at and above the boundary, including null. */
    @Test
    void greaterThanShouldRespectBoundary() {
        ValidationRule<Integer> rule = ValidationRules.greaterThan(0);
        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(-1));
        assertFalse(rule.isValid(0));
        assertTrue(rule.isValid(1));
        ValidationRule<Integer> reversed = ValidationRules.greaterThan(0, Comparator.reverseOrder());
        assertTrue(reversed.isValid(-1));
        assertFalse(reversed.isValid(0));
        assertFalse(reversed.isValid(1));
    }

    /** Verifies lessThan ordering below, at and above the boundary, including null. */
    @Test
    void lessThanShouldRespectBoundary() {
        ValidationRule<Integer> rule = ValidationRules.lessThan(0);
        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(-1));
        assertFalse(rule.isValid(0));
        assertFalse(rule.isValid(1));
        ValidationRule<Integer> reversed = ValidationRules.lessThan(0, Comparator.reverseOrder());
        assertFalse(reversed.isValid(-1));
        assertFalse(reversed.isValid(0));
        assertTrue(reversed.isValid(1));
    }

    /** Verifies atLeast ordering below, at and above the boundary, including null. */
    @Test
    void atLeastShouldRespectBoundary() {
        ValidationRule<Integer> rule = ValidationRules.atLeast(0);
        assertFalse(rule.isValid(null));
        assertFalse(rule.isValid(-1));
        assertTrue(rule.isValid(0));
        assertTrue(rule.isValid(1));
        ValidationRule<Integer> reversed = ValidationRules.atLeast(0, Comparator.reverseOrder());
        assertTrue(reversed.isValid(-1));
        assertTrue(reversed.isValid(0));
        assertFalse(reversed.isValid(1));
    }

    /** Verifies atMost ordering below, at and above the boundary, including null. */
    @Test
    void atMostShouldRespectBoundary() {
        ValidationRule<Integer> rule = ValidationRules.atMost(0);
        assertFalse(rule.isValid(null));
        assertTrue(rule.isValid(-1));
        assertTrue(rule.isValid(0));
        assertFalse(rule.isValid(1));
        ValidationRule<Integer> reversed = ValidationRules.atMost(0, Comparator.reverseOrder());
        assertFalse(reversed.isValid(-1));
        assertTrue(reversed.isValid(0));
        assertTrue(reversed.isValid(1));
    }

    /** Floating-point generic comparisons reject all non-finite candidates and bounds. */
    @Test
    void comparisonsShouldRejectNaNAndInfinity() {
        ValidationRule<Double> range = ValidationRules.range(-Double.MAX_VALUE, Double.MAX_VALUE);
        for (double invalid : new double[]{Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            assertFalse(range.isValid(invalid));
            assertFalse(ValidationRules.greaterThan(0.0).isValid(invalid));
            assertFalse(ValidationRules.lessThan(0.0).isValid(invalid));
            assertFalse(ValidationRules.atLeast(0.0).isValid(invalid));
            assertFalse(ValidationRules.atMost(0.0).isValid(invalid));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(invalid, 1.0));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(1.0, invalid));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.greaterThan(invalid));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.lessThan(invalid));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.atLeast(invalid));
            assertThrows(IllegalArgumentException.class, () -> ValidationRules.atMost(invalid));
        }
        ValidationRule<Float> floatRule = ValidationRules.range(-Float.MAX_VALUE, Float.MAX_VALUE);
        assertFalse(floatRule.isValid(Float.NaN));
        assertFalse(floatRule.isValid(Float.POSITIVE_INFINITY));
        assertFalse(floatRule.isValid(Float.NEGATIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.range(Float.NaN, 1f));
    }

    /** Documents natural floating-point ordering, which distinguishes negative and positive zero. */
    @Test
    void naturalComparisonShouldRespectSignedZero() {
        assertTrue(ValidationRules.range(-0.0, 0.0).isValid(-0.0));
        assertTrue(ValidationRules.greaterThan(-0.0).isValid(0.0));
        assertFalse(ValidationRules.atLeast(0.0).isValid(-0.0));
    }

    /** Sign validation is exact for the eight supported standard numeric types. */
    @Test
    void numericSignRulesShouldSupportAllStandardTypes() {
        Number[] positive = {(byte) 1, (short) 1, 1, Long.MAX_VALUE, Float.MIN_VALUE,
                Double.MIN_VALUE, BigInteger.ONE.shiftLeft(200), new BigDecimal("1E-1000")};
        Number[] negative = {(byte) -1, (short) -1, Integer.MIN_VALUE, Long.MIN_VALUE,
                -Float.MIN_VALUE, -Double.MIN_VALUE, BigInteger.ONE.shiftLeft(200).negate(),
                new BigDecimal("-1E-1000")};
        Number[] zero = {(byte) 0, (short) 0, 0, 0L, 0f, -0f, 0.0, -0.0,
                BigInteger.ZERO, new BigDecimal("0.000")};
        for (Number n : positive) {
            assertTrue(ValidationRules.positive().isValid(n));
            assertTrue(ValidationRules.nonNegative().isValid(n));
            assertFalse(ValidationRules.negative().isValid(n));
            assertFalse(ValidationRules.nonPositive().isValid(n));
        }
        for (Number n : negative) {
            assertTrue(ValidationRules.negative().isValid(n));
            assertTrue(ValidationRules.nonPositive().isValid(n));
            assertFalse(ValidationRules.positive().isValid(n));
            assertFalse(ValidationRules.nonNegative().isValid(n));
        }
        for (Number n : zero) {
            assertFalse(ValidationRules.positive().isValid(n));
            assertFalse(ValidationRules.negative().isValid(n));
            assertTrue(ValidationRules.nonNegative().isValid(n));
            assertTrue(ValidationRules.nonPositive().isValid(n));
        }
    }

    /** Every numeric sign rule rejects null, non-finite values and unsupported Number types. */
    @Test
    void numericSignRulesShouldRejectUnsupportedOrInvalidValues() {
        Number[] invalid = {null, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY,
                Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, new AtomicInteger(1)};
        for (Number n : invalid) {
            assertFalse(ValidationRules.positive().isValid(n));
            assertFalse(ValidationRules.negative().isValid(n));
            assertFalse(ValidationRules.nonNegative().isValid(n));
            assertFalse(ValidationRules.nonPositive().isValid(n));
        }
    }

    /** Explicit finite rules accept finite extremes and signed zero but no non-finite values. */
    @Test
    void finiteRulesShouldRejectNaNInfinityAndNull() {
        ValidationRule<Double> doubles = ValidationRules.finiteDouble();
        assertFalse(doubles.isValid(null));
        assertFalse(doubles.isValid(Double.NaN));
        assertFalse(doubles.isValid(Double.POSITIVE_INFINITY));
        assertFalse(doubles.isValid(Double.NEGATIVE_INFINITY));
        assertTrue(doubles.isValid(Double.MAX_VALUE));
        assertTrue(doubles.isValid(Double.MIN_VALUE));
        assertTrue(doubles.isValid(-0.0));

        ValidationRule<Float> floats = ValidationRules.finiteFloat();
        assertFalse(floats.isValid(null));
        assertFalse(floats.isValid(Float.NaN));
        assertFalse(floats.isValid(Float.POSITIVE_INFINITY));
        assertFalse(floats.isValid(Float.NEGATIVE_INFINITY));
        assertTrue(floats.isValid(Float.MAX_VALUE));
        assertTrue(floats.isValid(Float.MIN_VALUE));
        assertTrue(floats.isValid(-0f));
    }

    /** Precision and scale preserve the declared BigDecimal representation and reject null. */
    @Test
    void precisionAndScaleShouldCountTrailingZeros() {
        assertFalse(ValidationRules.maxPrecision(3).isValid(null));
        assertTrue(ValidationRules.maxPrecision(3).isValid(new BigDecimal("1.20")));
        assertFalse(ValidationRules.maxPrecision(3).isValid(new BigDecimal("1.200")));
        assertTrue(ValidationRules.maxPrecision(1).isValid(BigDecimal.ZERO));
        assertFalse(ValidationRules.maxScale(2).isValid(null));
        assertTrue(ValidationRules.maxScale(2).isValid(new BigDecimal("1.20")));
        assertFalse(ValidationRules.maxScale(2).isValid(new BigDecimal("1.200")));
        assertTrue(ValidationRules.maxScale(0).isValid(new BigDecimal("1E+5")));
        assertFalse(ValidationRules.maxScale(0).isValid(new BigDecimal("0.0")));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.maxPrecision(0));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.maxScale(-1));
    }

    /** SQL DECIMAL capacity checks exact representation, not just raw precision and scale. */
    @Test
    void decimalFitsShouldCheckIntegerCapacityAndFractionalRounding() {
        ValidationRule<BigDecimal> rule = ValidationRules.decimalFits(5, 2);
        for (String valid : new String[]{"999.99", "-999.99", "0", "0.00", "1.2300", "1E+2", "0.0100"}) {
            assertTrue(rule.isValid(new BigDecimal(valid)), valid);
        }
        for (String invalid : new String[]{"1000", "-1000", "0.001", "999.999", "1E+3", "0.0101"}) {
            assertFalse(rule.isValid(new BigDecimal(invalid)), invalid);
        }
        assertFalse(rule.isValid(null));
    }

    /** Handles zero integer capacity, integer-only decimal columns and extreme exponent values. */
    @Test
    void decimalFitsShouldHandleExtremeScalesWithoutRescaling() {
        ValidationRule<BigDecimal> fractions = ValidationRules.decimalFits(2, 2);
        assertTrue(fractions.isValid(new BigDecimal("0.99")));
        assertFalse(fractions.isValid(BigDecimal.ONE));
        assertTrue(ValidationRules.decimalFits(3, 0).isValid(new BigDecimal("999.000")));
        assertFalse(ValidationRules.decimalFits(3, 0).isValid(new BigDecimal("999.001")));
        assertFalse(fractions.isValid(new BigDecimal(BigInteger.ONE, Integer.MAX_VALUE)));
        assertFalse(fractions.isValid(new BigDecimal(BigInteger.ONE, Integer.MIN_VALUE)));
        assertTrue(fractions.isValid(new BigDecimal(BigInteger.ZERO, Integer.MAX_VALUE)));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.decimalFits(0, 0));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.decimalFits(2, -1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.decimalFits(2, 3));
    }

    /** String empty and length checks have explicit UTF-16 semantics and inclusive boundaries. */
    @Test
    void stringLengthRulesShouldDistinguishEmptyBlankAndUnicode() {
        assertFalse(ValidationRules.notEmpty().isValid(null));
        assertFalse(ValidationRules.notEmpty().isValid(""));
        assertTrue(ValidationRules.notEmpty().isValid(" "));
        assertFalse(ValidationRules.minLength(2).isValid(null));
        assertFalse(ValidationRules.minLength(2).isValid("a"));
        assertTrue(ValidationRules.minLength(2).isValid("ab"));
        assertTrue(ValidationRules.minLength(0).isValid(""));
        ValidationRule<String> range = ValidationRules.lengthRange(2, 3);
        assertFalse(range.isValid(null));
        assertFalse(range.isValid("a"));
        assertTrue(range.isValid("ab"));
        assertTrue(range.isValid("abc"));
        assertFalse(range.isValid("abcd"));
        assertTrue(range.isValid("\uD83D\uDE00")); // One supplementary code point occupies two UTF-16 units.
        assertTrue(ValidationRules.lengthRange(0, 0).isValid(""));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.minLength(-1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.lengthRange(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.lengthRange(2, 1));
    }

    /** Digits are ASCII only; sign, whitespace, Unicode digits and empty values are not allowed. */
    @Test
    void digitsShouldAcceptOnlyAsciiDecimalDigits() {
        ValidationRule<String> rule = ValidationRules.digits();
        assertTrue(rule.isValid("00123456789"));
        for (String invalid : new String[]{null, "", " ", "-1", "+1", "1.2", "1\n", "1a", "\u0967", "\uFF11"}) {
            assertFalse(rule.isValid(invalid));
        }
    }

    /** Binary length rules accept every byte value but enforce array length and nullability. */
    @Test
    void binaryRulesShouldCheckArrayLengthNotContent() {
        byte[] empty = new byte[0];
        byte[] two = {0, (byte) 0xff};
        assertFalse(ValidationRules.notEmptyBytes().isValid(null));
        assertFalse(ValidationRules.notEmptyBytes().isValid(empty));
        assertTrue(ValidationRules.notEmptyBytes().isValid(two));
        assertFalse(ValidationRules.minByteLength(2).isValid(null));
        assertFalse(ValidationRules.minByteLength(2).isValid(new byte[1]));
        assertTrue(ValidationRules.minByteLength(2).isValid(two));
        assertTrue(ValidationRules.minByteLength(0).isValid(empty));
        assertFalse(ValidationRules.maxByteLength(2).isValid(null));
        assertTrue(ValidationRules.maxByteLength(2).isValid(two));
        assertFalse(ValidationRules.maxByteLength(2).isValid(new byte[3]));
        assertTrue(ValidationRules.maxByteLength(0).isValid(empty));
        ValidationRule<byte[]> range = ValidationRules.byteLengthRange(1, 2);
        assertFalse(range.isValid(null));
        assertFalse(range.isValid(empty));
        assertTrue(range.isValid(new byte[1]));
        assertTrue(range.isValid(two));
        assertFalse(range.isValid(new byte[3]));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.minByteLength(-1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.maxByteLength(-1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.byteLengthRange(2, 1));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.byteLengthRange(-1, 1));
    }

    /** Legacy methods preserve the existing messages and behavior while delegating to generic rules. */
    @Test
    void existingIntegerFactoriesShouldRemainCompatible() {
        assertEquals("must be greater than zero", ValidationRules.positiveInteger().getMessage());
        assertEquals("must be between 1 and 2", ValidationRules.integerRange(1, 2).getMessage());
        assertFalse(ValidationRules.positiveInteger().isValid(null));
        assertFalse(ValidationRules.integerRange(1, 2).isValid(null));
        assertTrue(ValidationRules.positiveInteger().isValid(1));
        assertTrue(ValidationRules.integerRange(1, 2).isValid(2));
        assertThrows(IllegalArgumentException.class, () -> ValidationRules.integerRange(2, 1));
    }
}

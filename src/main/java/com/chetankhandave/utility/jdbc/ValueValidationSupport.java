package com.chetankhandave.utility.jdbc;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.function.IntPredicate;
import java.util.function.ToIntFunction;

/**
 * Internal implementation of ordered, numeric and length validation strategies.
 * The public factory API remains in ValidationRules.
 */
final class ValueValidationSupport {

    private ValueValidationSupport() {
        // Utility class.
    }

    /** Rejects null and non-finite floating-point values before comparison. */
    static boolean comparableValue(Object value) {
        return value != null
                && (!(value instanceof Double) || Double.isFinite((Double) value))
                && (!(value instanceof Float) || Float.isFinite((Float) value));
    }

    /** Checks configuration separately from invalid candidate data. */
    static void requireBound(Object bound) {
        if (!comparableValue(bound)) {
            throw new IllegalArgumentException("Comparison boundary must be non-null and finite");
        }
    }

    /** Creates a comparison strategy without unchecked casts or numeric conversion. */
    static <T> ValidationRule<T> compare(T bound, Comparator<? super T> comparator,
                                         IntPredicate condition, String message) {
        requireBound(bound);
        requireComparator(comparator);
        return new ValidationRule<>(value -> comparableValue(value)
                && condition.test(comparator.compare(value, bound)), message);
    }

    /** Creates an inclusive range and rejects an inverted configuration immediately. */
    static <T> ValidationRule<T> range(T minimum, T maximum,
                                       Comparator<? super T> comparator) {
        requireBound(minimum);
        requireBound(maximum);
        requireComparator(comparator);
        if (comparator.compare(minimum, maximum) > 0) {
            throw new IllegalArgumentException("Minimum value must not be greater than maximum value");
        }
        return new ValidationRule<>(value -> comparableValue(value)
                && comparator.compare(value, minimum) >= 0
                && comparator.compare(value, maximum) <= 0,
                "must be between " + minimum + " and " + maximum);
    }

    private static void requireComparator(Comparator<?> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator must not be null");
        }
    }

    /**
     * Exact sign for standard immutable Java numeric types. Unsupported Number
     * implementations (including mutable atomic numbers) are rejected instead
     * of silently truncating or approximating their values.
     */
    static <T extends Number> ValidationRule<T> sign(IntPredicate condition, String message) {
        return new ValidationRule<>(value -> {
            if (!comparableValue(value)) {
                return false;
            }
            int sign;
            if (value instanceof BigDecimal) {
                sign = ((BigDecimal) value).signum();
            } else if (value instanceof BigInteger) {
                sign = ((BigInteger) value).signum();
            } else if (value instanceof Byte || value instanceof Short
                    || value instanceof Integer || value instanceof Long) {
                sign = Long.compare(value.longValue(), 0L);
            } else if (value instanceof Float || value instanceof Double) {
                // Both positive and negative floating-point zero are mathematical zero.
                double number = value.doubleValue();
                sign = number > 0 ? 1 : number < 0 ? -1 : 0;
            } else {
                return false;
            }
            return condition.test(sign);
        }, message);
    }

    /** Shares length validation across String and byte[] without losing type safety. */
    static <T> ValidationRule<T> length(int minimum, int maximum,
                                        ToIntFunction<T> length, String message) {
        if (minimum < 0 || maximum < minimum) {
            throw new IllegalArgumentException("Length bounds must satisfy 0 <= minimum <= maximum");
        }
        return new ValidationRule<>(value -> {
            if (value == null) {
                return false;
            }
            int size = length.applyAsInt(value);
            return size >= minimum && size <= maximum;
        }, message);
    }

    /**
     * Checks exact representability in DECIMAL(precision, scale), without
     * rounding or creating a potentially enormous rescaled BigDecimal.
     * Trailing fractional zeros may be discarded without loss.
     */
    static boolean fitsDecimal(BigDecimal value, int precision, int scale) {
        if (value == null) {
            return false;
        }
        if (value.signum() == 0) {
            return true;
        }
        long integerDigits = (long) value.precision() - value.scale();
        if (integerDigits > (long) precision - scale) {
            return false;
        }
        long excessScale = (long) value.scale() - scale;
        if (excessScale <= 0) {
            return true;
        }
        // A nonzero unscaled value cannot have as many trailing zeros as digits.
        if (excessScale >= value.precision()) {
            return false;
        }
        String digits = value.unscaledValue().abs().toString();
        for (int i = digits.length() - 1; i >= digits.length() - excessScale; i--) {
            if (digits.charAt(i) != '0') {
                return false;
            }
        }
        return true;
    }
}

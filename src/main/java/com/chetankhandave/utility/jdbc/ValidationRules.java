package com.chetankhandave.utility.jdbc;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.function.IntPredicate;
import java.util.regex.Pattern;

/**
 * Factory methods for commonly used {@link ValidationRule} instances.
 *
 * <p>These rules are intentionally independent of JDBC and database state so
 * they can be reused for validating values before SQL execution.</p>
 *
 * <p>All value-validation rules are null-safe: passing {@code null} directly to
 * {@link ValidationRule#isValid(Object)} returns {@code false} instead of
 * throwing {@link NullPointerException}. JDBC nullability is still controlled
 * primarily by {@link SqlParameter#required} and {@link SqlParameter#nullable}.</p>
 */
public final class ValidationRules {

    private ValidationRules() {
        // Prevent instantiation of this utility class.
    }

    /**
     * Requires a string to contain at least one non-whitespace character.
     *
     * @return rule that rejects null, empty, and whitespace-only strings
     */
    public static ValidationRule<String> notBlank() {
        return new ValidationRule<String>(
                value -> value != null && !value.trim().isEmpty(),
                "must not be blank");
    }

    /**
     * Restricts the maximum number of Java characters in a string.
     *
     * @param max maximum permitted length, zero or greater
     * @return maximum-length validation rule; null values are invalid
     * @throws IllegalArgumentException when {@code max} is negative
     */
    public static ValidationRule<String> maxLength(final int max) {
        if (max < 0) {
            throw new IllegalArgumentException("Maximum length must not be negative");
        }

        return new ValidationRule<String>(
                value -> value != null && value.length() <= max,
                "length must not exceed " + max);
    }

    /**
     * Requires the complete String value to match the supplied regular
     * expression.
     *
     * <p>The regular expression is compiled once when the rule is created and
     * {@link java.util.regex.Matcher#matches()} semantics are used, meaning the
     * entire value must match the pattern. Null values are rejected safely.</p>
     *
     * @param regex regular expression describing the complete allowed format
     * @return rule that accepts only non-null Strings matching the supplied pattern
     * @throws IllegalArgumentException when {@code regex} is null or blank
     * @throws java.util.regex.PatternSyntaxException when the expression is invalid
     */
    public static ValidationRule<String> matchesPattern(final String regex) {
        if (regex == null || regex.trim().isEmpty()) {
            throw new IllegalArgumentException("Regular expression must not be null or blank");
        }

        final Pattern pattern = Pattern.compile(regex);

        return new ValidationRule<String>(
                value -> value != null && pattern.matcher(value).matches(),
                "must match pattern " + regex);
    }

    /**
     * Requires a non-empty String to contain only ASCII letters and digits.
     *
     * <p>Allowed characters are {@code A-Z}, {@code a-z}, and {@code 0-9}.
     * Null values, spaces, punctuation, quotes, angle brackets, tabs, newlines,
     * and other characters are rejected.</p>
     *
     * @return rule allowing only one or more ASCII alphanumeric characters
     */
    public static ValidationRule<String> alphanumeric() {
        return new ValidationRule<String>(
                value -> value != null && value.matches("[A-Za-z0-9]+"),
                "must contain only alphanumeric characters");
    }

    /**
     * Requires a non-empty String to contain only ASCII letters, digits, and
     * the ordinary space character.
     *
     * <p>Allowed characters are {@code A-Z}, {@code a-z}, {@code 0-9}, and
     * {@code ' '}. Null values, tabs, line breaks, punctuation, quotes, and
     * angle brackets are rejected. Leading, trailing, and repeated ordinary
     * spaces remain allowed by this character-set rule.</p>
     *
     * @return rule allowing ASCII alphanumeric characters and ordinary spaces
     */
    public static ValidationRule<String> alphanumericWithSpace() {
        return new ValidationRule<String>(
                value -> value != null && value.matches("[A-Za-z0-9 ]+"),
                "must contain only alphanumeric characters and spaces");
    }

    /**
     * Requires an integer to be greater than zero.
     *
     * @return positive-integer validation rule; null values are invalid
     */
    public static ValidationRule<Integer> positiveInteger() {
        return new ValidationRule<Integer>(
                value -> value != null && value > 0,
                "must be greater than zero");
    }

    /**
     * Requires an integer to fall within an inclusive range.
     *
     * @param minimum smallest valid value
     * @param maximum largest valid value
     * @return inclusive-range validation rule; null values are invalid
     * @throws IllegalArgumentException when minimum is greater than maximum
     */
    public static ValidationRule<Integer> integerRange(final int minimum, final int maximum) {
        if (minimum > maximum) {
            throw new IllegalArgumentException(
                    "Minimum value must not be greater than maximum value");
        }

        return new ValidationRule<Integer>(
                value -> value != null && value >= minimum && value <= maximum,
                "must be between " + minimum + " and " + maximum);
    }

    /**
     * Requires a value to exactly match one member of a configured whitelist.
     *
     * <p>Matching uses the normal {@link Object#equals(Object)} contract, so
     * String comparisons performed by this generic rule are case-sensitive.
     * Null values are rejected safely.</p>
     *
     * <p>JDBC nullability should be expressed with {@link SqlParameter#nullable}
     * rather than by adding {@code null} to the allowed-values list.</p>
     *
     * @param allowedValues values that are permitted for the parameter
     * @param <T> Java type being validated
     * @return validation rule that accepts only one of the configured values
     * @throws IllegalArgumentException when the allowed-values array is null,
     *                                  empty, or contains a null element
     */
    @SafeVarargs
    public static <T> ValidationRule<T> allowedValues(final T... allowedValues) {
        validateAllowedValues(allowedValues);

        final T[] values = Arrays.copyOf(allowedValues, allowedValues.length);

        return new ValidationRule<T>(
                value -> value != null && Arrays.asList(values).contains(value),
                "must be one of " + Arrays.toString(values));
    }

    /**
     * Requires a String to match one member of a configured whitelist while
     * ignoring character case. Null values are rejected safely.
     *
     * @param allowedValues String values that are permitted for the parameter
     * @return case-insensitive allowed-values validation rule
     * @throws IllegalArgumentException when the allowed-values array is null,
     *                                  empty, or contains a null element
     */
    public static ValidationRule<String> allowedValuesIgnoreCase(
            final String... allowedValues) {
        validateAllowedValues(allowedValues);

        final String[] values = Arrays.copyOf(allowedValues, allowedValues.length);

        return new ValidationRule<String>(
                value -> {
                    if (value == null) {
                        return false;
                    }
                    for (String allowedValue : values) {
                        if (allowedValue.equalsIgnoreCase(value)) {
                            return true;
                        }
                    }
                    return false;
                },
                "must be one of " + Arrays.toString(values) + " (case-insensitive)");
    }


    /**
     * Requires a non-null value of any Java type.
     *
     * <p>This is useful outside JDBC. For JDBC parameters, required() rejects
     * null and nullable() permits null without evaluating any rule.</p>
     *
     * @param <T> Java type of the value
     * @return rule that rejects null and accepts every non-null value
     */
    public static <T> ValidationRule<T> notNull() {
        return new ValidationRule<>(value -> value != null, "must not be null");
    }

    /**
     * Requires a timestamp strictly before the supplied boundary.
     * Comparison uses the instant represented by the timestamp, including nanoseconds.
     *
     * @param boundary comparison boundary, snapshotted when the rule is created
     * @return null-safe timestamp validation rule
     * @throws IllegalArgumentException when boundary is null
     */
    public static ValidationRule<Timestamp> timestampBefore(Timestamp boundary) {
        return timestampComparison(boundary, comparison -> comparison < 0,
                "must be strictly before ");
    }

    /**
     * Requires a timestamp strictly after the supplied boundary.
     * Comparison uses the instant represented by the timestamp, including nanoseconds.
     *
     * @param boundary comparison boundary, snapshotted when the rule is created
     * @return null-safe timestamp validation rule
     * @throws IllegalArgumentException when boundary is null
     */
    public static ValidationRule<Timestamp> timestampAfter(Timestamp boundary) {
        return timestampComparison(boundary, comparison -> comparison > 0,
                "must be strictly after ");
    }

    /**
     * Requires a timestamp on or before the supplied boundary.
     * Comparison uses the instant represented by the timestamp, including nanoseconds.
     *
     * @param boundary comparison boundary, snapshotted when the rule is created
     * @return null-safe timestamp validation rule
     * @throws IllegalArgumentException when boundary is null
     */
    public static ValidationRule<Timestamp> timestampOnOrBefore(Timestamp boundary) {
        return timestampComparison(boundary, comparison -> comparison <= 0,
                "must be on or before ");
    }

    /**
     * Requires a timestamp on or after the supplied boundary.
     * Comparison uses the instant represented by the timestamp, including nanoseconds.
     *
     * @param boundary comparison boundary, snapshotted when the rule is created
     * @return null-safe timestamp validation rule
     * @throws IllegalArgumentException when boundary is null
     */
    public static ValidationRule<Timestamp> timestampOnOrAfter(Timestamp boundary) {
        return timestampComparison(boundary, comparison -> comparison >= 0,
                "must be on or after ");
    }

    /**
     * Requires a timestamp within an inclusive range, including both endpoints.
     * Equal endpoints are allowed; the input must then represent that exact instant.
     *
     * @param minimum earliest allowed timestamp
     * @param maximum latest allowed timestamp
     * @return null-safe range rule using immutable snapshots of the bounds
     * @throws IllegalArgumentException when a boundary is null or the range is inverted
     */
    public static ValidationRule<Timestamp> timestampRange(Timestamp minimum, Timestamp maximum) {
        final Instant lower = snapshot(minimum, "Minimum timestamp");
        final Instant upper = snapshot(maximum, "Maximum timestamp");
        if (lower.isAfter(upper)) {
            throw new IllegalArgumentException("Minimum timestamp must not be after maximum timestamp");
        }

        return new ValidationRule<>(value -> {
            if (value == null) {
                return false;
            }
            // Read the candidate once and compare at full nanosecond precision.
            Instant candidate = value.toInstant();
            return !candidate.isBefore(lower) && !candidate.isAfter(upper);
        }, "must be between " + lower + " and " + upper + " (inclusive)");
    }

    /**
     * Requires a timestamp strictly in the past, using the system UTC clock.
     *
     * @return null-safe rule comparing against the current instant at validation time
     * @see #pastTimestamp(Clock)
     */
    public static ValidationRule<Timestamp> pastTimestamp() {
        return pastTimestamp(Clock.systemUTC());
    }

    /**
     * Requires a timestamp strictly in the past, relative to the supplied clock.
     *
     * @param clock time source, read once for each non-null validation
     * @return null-safe rule; a fixed clock enables deterministic testing
     * @throws IllegalArgumentException when clock is null
     */
    public static ValidationRule<Timestamp> pastTimestamp(Clock clock) {
        return timestampRelativeToClock(clock, comparison -> comparison < 0,
                "must be strictly in the past");
    }

    /**
     * Requires a timestamp in the past or present, using the system UTC clock.
     *
     * @return null-safe rule comparing against the current instant at validation time
     * @see #pastOrPresentTimestamp(Clock)
     */
    public static ValidationRule<Timestamp> pastOrPresentTimestamp() {
        return pastOrPresentTimestamp(Clock.systemUTC());
    }

    /**
     * Requires a timestamp in the past or present, relative to the supplied clock.
     *
     * @param clock time source, read once for each non-null validation
     * @return null-safe rule; a fixed clock enables deterministic testing
     * @throws IllegalArgumentException when clock is null
     */
    public static ValidationRule<Timestamp> pastOrPresentTimestamp(Clock clock) {
        return timestampRelativeToClock(clock, comparison -> comparison <= 0,
                "must be in the past or present");
    }

    /**
     * Requires a timestamp strictly in the future, using the system UTC clock.
     *
     * @return null-safe rule comparing against the current instant at validation time
     * @see #futureTimestamp(Clock)
     */
    public static ValidationRule<Timestamp> futureTimestamp() {
        return futureTimestamp(Clock.systemUTC());
    }

    /**
     * Requires a timestamp strictly in the future, relative to the supplied clock.
     *
     * @param clock time source, read once for each non-null validation
     * @return null-safe rule; a fixed clock enables deterministic testing
     * @throws IllegalArgumentException when clock is null
     */
    public static ValidationRule<Timestamp> futureTimestamp(Clock clock) {
        return timestampRelativeToClock(clock, comparison -> comparison > 0,
                "must be strictly in the future");
    }

    /**
     * Requires a timestamp in the future or present, using the system UTC clock.
     *
     * @return null-safe rule comparing against the current instant at validation time
     * @see #futureOrPresentTimestamp(Clock)
     */
    public static ValidationRule<Timestamp> futureOrPresentTimestamp() {
        return futureOrPresentTimestamp(Clock.systemUTC());
    }

    /**
     * Requires a timestamp in the future or present, relative to the supplied clock.
     *
     * @param clock time source, read once for each non-null validation
     * @return null-safe rule; a fixed clock enables deterministic testing
     * @throws IllegalArgumentException when clock is null
     */
    public static ValidationRule<Timestamp> futureOrPresentTimestamp(Clock clock) {
        return timestampRelativeToClock(clock, comparison -> comparison >= 0,
                "must be in the future or present");
    }

    /**
     * Builds a comparison rule using a predicate over the Instant comparison result.
     * Capturing an immutable Instant avoids retaining a mutable JDBC Timestamp.
     */
    private static ValidationRule<Timestamp> timestampComparison(
            Timestamp boundary, IntPredicate comparisonRule, String messagePrefix) {
        final Instant bound = snapshot(boundary, "Timestamp boundary");
        return new ValidationRule<>(
                value -> value != null && comparisonRule.test(value.toInstant().compareTo(bound)),
                messagePrefix + bound);
    }

    /**
     * Builds a clock-relative rule. Do not cache the current time when constructing
     * the rule: a reusable rule must observe the current instant on each invocation.
     * A caller-supplied Clock should obey the standard Clock thread-safety contract.
     */
    private static ValidationRule<Timestamp> timestampRelativeToClock(
            Clock clock, IntPredicate comparisonRule, String message) {
        if (clock == null) {
            throw new IllegalArgumentException("Clock must not be null");
        }

        return new ValidationRule<>(
                value -> value != null
                        && comparisonRule.test(value.toInstant().compareTo(clock.instant())),
                message);
    }

    /** Rejects missing configuration and captures a nanosecond-precise immutable bound. */
    private static Instant snapshot(Timestamp boundary, String name) {
        if (boundary == null) {
            throw new IllegalArgumentException(name + " must not be null");
        }
        return boundary.toInstant();
    }

    /** Validates configuration shared by the allowed-values factory methods. */
    private static <T> void validateAllowedValues(final T[] allowedValues) {
        if (allowedValues == null || allowedValues.length == 0) {
            throw new IllegalArgumentException(
                    "Allowed values must not be null or empty");
        }

        for (T allowedValue : allowedValues) {
            if (allowedValue == null) {
                throw new IllegalArgumentException(
                        "Allowed values must not contain null");
            }
        }
    }
}

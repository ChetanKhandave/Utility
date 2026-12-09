package com.chetankhandave.utility.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises timestamp validation, JDBC binding and actual SQL execution
 * using H2. No JDBC collaborator is mocked.
 *
 * <p>TIMESTAMP(9) preserves nanoseconds in H2. Production database precision
 * and timestamp/time-zone mapping must still be verified with its own driver.</p>
 */
class TimestampValidationRulesIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00.123456789Z");
    private static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);
    private Connection connection;

    /** Creates an isolated in-memory database for every test, including parallel runs. */
    @BeforeEach
    void setUp() throws SQLException {
        connection = DriverManager.getConnection("jdbc:h2:mem:timestamp_" + UUID.randomUUID());
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE EVENT_LOG (ID INT PRIMARY KEY, "
                    + "EVENT_TIME TIMESTAMP(9))");
        }
    }

    /** Closing the last connection also destroys the in-memory database. */
    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    /** Verifies all fixed comparison rules can bind and persist valid nanosecond values. */
    @Test
    void fixedComparisonRulesShouldPersistMatchingTimestamps() throws SQLException {
        Timestamp earlier = Timestamp.from(NOW.minusNanos(1));
        Timestamp equal = Timestamp.from(NOW);
        Timestamp later = Timestamp.from(NOW.plusNanos(1));

        insert(1, SqlParameter.required("eventTime", earlier, Types.TIMESTAMP,
                ValidationRules.timestampBefore(equal)));
        insert(2, SqlParameter.required("eventTime", later, Types.TIMESTAMP,
                ValidationRules.timestampAfter(equal)));
        insert(3, SqlParameter.required("eventTime", equal, Types.TIMESTAMP,
                ValidationRules.timestampOnOrBefore(equal)));
        insert(4, SqlParameter.required("eventTime", equal, Types.TIMESTAMP,
                ValidationRules.timestampOnOrAfter(equal)));

        assertEquals(earlier, readTimestamp(1));
        assertEquals(later, readTimestamp(2));
        assertEquals(equal, readTimestamp(3));
        assertEquals(equal, readTimestamp(4));
    }

    /** Strict and inclusive comparison failures must prevent all four attempted inserts. */
    @Test
    void fixedComparisonRulesShouldPreventInvalidInserts() throws SQLException {
        Timestamp equal = Timestamp.from(NOW);
        assertRejected(1, equal, ValidationRules.timestampBefore(equal));
        assertRejected(2, equal, ValidationRules.timestampAfter(equal));
        assertRejected(3, Timestamp.from(NOW.plusNanos(1)),
                ValidationRules.timestampOnOrBefore(equal));
        assertRejected(4, Timestamp.from(NOW.minusNanos(1)),
                ValidationRules.timestampOnOrAfter(equal));
    }

    /** Both range endpoints survive the full JDBC round trip without losing fractional precision. */
    @Test
    void timestampRangeShouldPersistInclusiveBoundaries() throws SQLException {
        Timestamp lower = Timestamp.from(NOW);
        Timestamp upper = Timestamp.from(NOW.plusNanos(2));
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(lower, upper);
        insert(1, SqlParameter.required("eventTime", lower, Types.TIMESTAMP, rule));
        insert(2, SqlParameter.required("eventTime", upper, Types.TIMESTAMP, rule));
        assertEquals(lower, readTimestamp(1));
        assertEquals(upper, readTimestamp(2));
    }

    /** A value just outside either range endpoint must fail validation without creating rows. */
    @Test
    void timestampRangeShouldPreventOutOfRangeInserts() throws SQLException {
        ValidationRule<Timestamp> rule = ValidationRules.timestampRange(
                Timestamp.from(NOW), Timestamp.from(NOW.plusNanos(2)));
        assertRejected(1, Timestamp.from(NOW.minusNanos(1)), rule);
        assertRejected(2, Timestamp.from(NOW.plusNanos(3)), rule);
    }

    /** Fixed-clock rules accept the correct past, future, and equal instants through JDBC. */
    @Test
    void clockRulesShouldPersistMatchingTimestamps() throws SQLException {
        Timestamp earlier = Timestamp.from(NOW.minusNanos(1));
        Timestamp equal = Timestamp.from(NOW);
        Timestamp later = Timestamp.from(NOW.plusNanos(1));

        insert(1, SqlParameter.required("eventTime", earlier, Types.TIMESTAMP,
                ValidationRules.pastTimestamp(FIXED)));
        insert(2, SqlParameter.required("eventTime", equal, Types.TIMESTAMP,
                ValidationRules.pastOrPresentTimestamp(FIXED)));
        insert(3, SqlParameter.required("eventTime", later, Types.TIMESTAMP,
                ValidationRules.futureTimestamp(FIXED)));
        insert(4, SqlParameter.required("eventTime", equal, Types.TIMESTAMP,
                ValidationRules.futureOrPresentTimestamp(FIXED)));

        assertEquals(earlier, readTimestamp(1));
        assertEquals(equal, readTimestamp(2));
        assertEquals(later, readTimestamp(3));
        assertEquals(equal, readTimestamp(4));
    }

    /** Clock-relative validation rejects equal values for strict rules and wrong-side values for inclusive rules. */
    @Test
    void clockRulesShouldPreventInvalidInserts() throws SQLException {
        assertRejected(1, Timestamp.from(NOW), ValidationRules.pastTimestamp(FIXED));
        assertRejected(2, Timestamp.from(NOW.plusNanos(1)), ValidationRules.pastOrPresentTimestamp(FIXED));
        assertRejected(3, Timestamp.from(NOW), ValidationRules.futureTimestamp(FIXED));
        assertRejected(4, Timestamp.from(NOW.minusNanos(1)), ValidationRules.futureOrPresentTimestamp(FIXED));
    }

    /** Required timestamps reject null before SQL execution even with otherwise valid configured rules. */
    @Test
    void requiredTimestampShouldRejectNullWithoutInserting() throws SQLException {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> insert(1, SqlParameter.required("eventTime", (Timestamp) null,
                        Types.TIMESTAMP, ValidationRules.pastTimestamp(FIXED))));
        assertEquals("eventTime must not be null", exception.getMessage());
        assertFalse(recordExists(1));
    }

    /** Nullable timestamps skip every attached rule and persist a genuine SQL NULL. */
    @Test
    void nullableTimestampShouldPersistNullWithAllRulesAttached() throws SQLException {
        Timestamp bound = Timestamp.from(NOW);
        insert(1, SqlParameter.nullable("eventTime", (Timestamp) null, Types.TIMESTAMP,
                ValidationRules.notNull(),
                ValidationRules.timestampBefore(bound),
                ValidationRules.timestampAfter(bound),
                ValidationRules.timestampOnOrBefore(bound),
                ValidationRules.timestampOnOrAfter(bound),
                ValidationRules.timestampRange(bound, bound),
                ValidationRules.pastTimestamp(FIXED),
                ValidationRules.pastOrPresentTimestamp(FIXED),
                ValidationRules.futureTimestamp(FIXED),
                ValidationRules.futureOrPresentTimestamp(FIXED)));
        assertTrue(recordExists(1));
        assertNull(readTimestamp(1));
    }

    /** An optional parameter still validates any supplied non-null timestamp. */
    @Test
    void nullableTimestampShouldRejectInvalidNonNullValue() throws SQLException {
        ValidationRule<Timestamp> rule = ValidationRules.futureTimestamp(FIXED);
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> insert(1, SqlParameter.nullable("eventTime", Timestamp.from(NOW),
                        Types.TIMESTAMP, rule)));
        assertEquals("eventTime: " + rule.getMessage(), exception.getMessage());
        assertFalse(recordExists(1));
    }

    /** A valid non-null optional value is still persisted, including its nanosecond component. */
    @Test
    void nullableTimestampShouldPersistValidNonNullValue() throws SQLException {
        Timestamp value = Timestamp.from(NOW.plusNanos(1));
        insert(1, SqlParameter.nullable("eventTime", value, Types.TIMESTAMP,
                ValidationRules.futureTimestamp(FIXED)));
        assertEquals(value, readTimestamp(1));
    }

    /** An invalid timestamp must leave an existing database row unchanged during UPDATE. */
    @Test
    void invalidTimestampShouldNotModifyExistingRow() throws SQLException {
        Timestamp original = Timestamp.from(NOW);
        insert(1, SqlParameter.required("eventTime", original, Types.TIMESTAMP));
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE EVENT_LOG SET EVENT_TIME = ? WHERE ID = ?")) {
            assertThrows(IllegalArgumentException.class, () -> {
                PreparedStatementBinder.bind(statement,
                        SqlParameter.required("eventTime", Timestamp.from(NOW.minusNanos(1)),
                                Types.TIMESTAMP, ValidationRules.futureTimestamp(FIXED)),
                        SqlParameter.required("id", 1, Types.INTEGER));
                statement.executeUpdate();
            });
        }
        assertEquals(original, readTimestamp(1));
    }

    /** Verifies that multiple compatible rules can be composed for one timestamp parameter. */
    @Test
    void timestampRulesShouldComposeWithGenericNotNull() throws SQLException {
        Timestamp value = Timestamp.from(NOW);
        insert(1, SqlParameter.required("eventTime", value, Types.TIMESTAMP,
                ValidationRules.notNull(),
                ValidationRules.timestampOnOrBefore(value),
                ValidationRules.timestampOnOrAfter(value),
                ValidationRules.pastOrPresentTimestamp(FIXED)));
        assertEquals(value, readTimestamp(1));
    }

    /** Each rule failure must expose the parameter and its constraint and leave no row behind. */
    private void assertRejected(int id, Timestamp value, ValidationRule<Timestamp> rule)
            throws SQLException {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> insert(id, SqlParameter.required("eventTime", value, Types.TIMESTAMP, rule)));
        assertEquals("eventTime: " + rule.getMessage(), exception.getMessage());
        assertFalse(recordExists(id));
    }

    /** Uses the production binder and a real JDBC driver to insert a validated parameter. */
    private void insert(int id, SqlParameter<Timestamp> timestamp) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO EVENT_LOG (ID, EVENT_TIME) VALUES (?, ?)")) {
            PreparedStatementBinder.bind(statement,
                    SqlParameter.required("id", id, Types.INTEGER), timestamp);
            assertEquals(1, statement.executeUpdate());
        }
    }

    /** Reads the stored JDBC timestamp, checking SQL NULL rather than assuming it. */
    private Timestamp readTimestamp(int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT EVENT_TIME FROM EVENT_LOG WHERE ID = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                Timestamp value = result.getTimestamp(1);
                assertEquals(value == null, result.wasNull());
                return value;
            }
        }
    }

    /** Checks the database state independently of the validation and binding path. */
    private boolean recordExists(int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM EVENT_LOG WHERE ID = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getInt(1) != 0;
            }
        }
    }
}

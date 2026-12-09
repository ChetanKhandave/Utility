package com.chetankhandave.utility.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exercises generic and specialized rules through the production JDBC binder
 * and real H2 SQL execution. Every test uses a separate in-memory database.
 *
 * <p>H2 verifies standard JDBC behavior; driver-specific conversions and
 * Oracle NUMBER, DATE and TIMESTAMP types still require Oracle tests.</p>
 */
class GenericValidationRulesIntegrationTest {

    private Connection connection;
    private static final Instant NOW = Instant.parse("2024-02-29T12:00:00.123456789Z");
    private static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);

    /** Creates nullable columns representing the supported JDBC value families. */
    @BeforeEach
    void setUp() throws SQLException {
        connection = DriverManager.getConnection("jdbc:h2:mem:generic_validation_" + UUID.randomUUID());
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE SAMPLE_DATA (ID INT PRIMARY KEY, "
                    + "INT_VAL INTEGER, LONG_VAL BIGINT, FLOAT_VAL REAL, DOUBLE_VAL DOUBLE PRECISION, "
                    + "AMOUNT DECIMAL(5,2), CODE VARCHAR(8), PAYLOAD VARBINARY(8), "
                    + "DATE_VAL DATE, LOCAL_TS TIMESTAMP(9), OFFSET_TS TIMESTAMP(9) WITH TIME ZONE)");
        }
    }

    /** Closing the final connection destroys this test's database. */
    @AfterEach
    void tearDown() throws SQLException {
        if (connection != null) {
            connection.close();
        }
    }

    /** Generic range and sign rules bind different integer types without lossy numeric conversion. */
    @Test
    void genericNumericRulesShouldPersistIntegerAndLong() throws SQLException {
        insert(1, "INT_VAL, LONG_VAL", SqlParameter.required("count", 10, Types.INTEGER,
                        ValidationRules.range(1, 10), ValidationRules.positive()),
                SqlParameter.required("reference", Long.MAX_VALUE, Types.BIGINT,
                        ValidationRules.range(1L, Long.MAX_VALUE), ValidationRules.positive()));
        assertEquals(Integer.valueOf(10), read(1, "INT_VAL", Integer.class));
        assertEquals(Long.valueOf(Long.MAX_VALUE), read(1, "LONG_VAL", Long.class));
    }

    /** Failed generic comparisons prevent SQL execution for integer and long values. */
    @Test
    void invalidNumericRangeShouldPreventInsert() throws SQLException {
        assertRejected(1, "INT_VAL", SqlParameter.required("count", 11, Types.INTEGER,
                ValidationRules.range(1, 10)));
        assertRejected(2, "LONG_VAL", SqlParameter.required("reference", Long.MIN_VALUE, Types.BIGINT,
                ValidationRules.positive()));
    }

    /** Finite floating-point inputs persist through REAL and DOUBLE columns. */
    @Test
    void finiteFloatingValuesShouldPersist() throws SQLException {
        insert(1, "FLOAT_VAL, DOUBLE_VAL",
                SqlParameter.required("rate", 1.25f, Types.REAL,
                        ValidationRules.finiteFloat(), ValidationRules.range(1f, 2f)),
                SqlParameter.required("ratio", -2.5d, Types.DOUBLE,
                        ValidationRules.finiteDouble(), ValidationRules.negative()));
        assertEquals(Float.valueOf(1.25f), read(1, "FLOAT_VAL", Float.class));
        assertEquals(Double.valueOf(-2.5d), read(1, "DOUBLE_VAL", Double.class));
    }

    /** Non-finite inputs are rejected by rules, not left to driver-specific handling. */
    @Test
    void nonFiniteFloatingValuesShouldPreventInsert() throws SQLException {
        assertRejected(1, "FLOAT_VAL", SqlParameter.required("rate", Float.NaN, Types.REAL,
                ValidationRules.finiteFloat()));
        assertRejected(2, "DOUBLE_VAL", SqlParameter.required("ratio", Double.POSITIVE_INFINITY,
                Types.DOUBLE, ValidationRules.range(-100d, 100d)));
        assertRejected(3, "DOUBLE_VAL", SqlParameter.required("ratio", Double.NEGATIVE_INFINITY,
                Types.DOUBLE, ValidationRules.negative()));
    }

    /** Values fitting DECIMAL exactly persist, including removable trailing fractional zeros. */
    @Test
    void decimalFitsShouldPersistWithoutRounding() throws SQLException {
        ValidationRule<BigDecimal> rule = ValidationRules.decimalFits(5, 2);
        insert(1, "AMOUNT", SqlParameter.required("amount", new BigDecimal("999.99"),
                Types.DECIMAL, rule));
        insert(2, "AMOUNT", SqlParameter.required("amount", new BigDecimal("1.2300"),
                Types.DECIMAL, rule));
        assertEquals(new BigDecimal("999.99"), read(1, "AMOUNT", BigDecimal.class));
        assertEquals(new BigDecimal("1.23"), read(2, "AMOUNT", BigDecimal.class));
    }

    /** Invalid decimal capacity or scale is rejected before the database can round or overflow. */
    @Test
    void decimalRulesShouldPreventOverflowAndRounding() throws SQLException {
        assertRejected(1, "AMOUNT", SqlParameter.required("amount", new BigDecimal("1000"),
                Types.DECIMAL, ValidationRules.decimalFits(5, 2)));
        assertRejected(2, "AMOUNT", SqlParameter.required("amount", new BigDecimal("1.234"),
                Types.DECIMAL, ValidationRules.decimalFits(5, 2)));
        assertRejected(3, "AMOUNT", SqlParameter.required("amount", new BigDecimal("1.230"),
                Types.DECIMAL, ValidationRules.maxScale(2)));
        assertRejected(4, "AMOUNT", SqlParameter.required("amount", new BigDecimal("12.30"),
                Types.DECIMAL, ValidationRules.maxPrecision(3)));
    }

    /** String digit/length and binary length rules compose and retain the original data. */
    @Test
    void stringAndBinaryRulesShouldPersistMatchingData() throws SQLException {
        byte[] payload = {0, (byte) 0xff, 42};
        insert(1, "CODE, PAYLOAD",
                SqlParameter.required("code", "0012", Types.VARCHAR,
                        ValidationRules.digits(), ValidationRules.lengthRange(4, 8)),
                SqlParameter.required("payload", payload, Types.VARBINARY,
                        ValidationRules.notEmptyBytes(), ValidationRules.byteLengthRange(1, 8)));
        assertEquals("0012", read(1, "CODE", String.class));
        assertArrayEquals(payload, read(1, "PAYLOAD", byte[].class));
    }

    /** Validation prevents malformed codes and oversized or empty binary payloads from being written. */
    @Test
    void stringAndBinaryRulesShouldRejectInvalidData() throws SQLException {
        assertRejected(1, "CODE", SqlParameter.required("code", "12a", Types.VARCHAR,
                ValidationRules.digits()));
        assertRejected(2, "CODE", SqlParameter.required("code", "", Types.VARCHAR,
                ValidationRules.minLength(1)));
        assertRejected(3, "PAYLOAD", SqlParameter.required("payload", new byte[9], Types.VARBINARY,
                ValidationRules.maxByteLength(8)));
        assertRejected(4, "PAYLOAD", SqlParameter.required("payload", new byte[0], Types.VARBINARY,
                ValidationRules.notEmptyBytes()));
    }

    /** Both JDBC Date and LocalDate can be validated and persisted as DATE values. */
    @Test
    void calendarDateRulesShouldPersistLeapDay() throws SQLException {
        LocalDate leapDay = LocalDate.of(2024, 2, 29);
        Date jdbcDate = Date.valueOf(leapDay);
        insert(1, "DATE_VAL", SqlParameter.required("date", jdbcDate, Types.DATE,
                TemporalValidationRules.sqlDateRange(Date.valueOf("2024-02-28"), jdbcDate),
                TemporalValidationRules.pastOrPresentSqlDate(FIXED)));
        insert(2, "DATE_VAL", SqlParameter.required("date", leapDay, Types.DATE,
                ValidationRules.range(leapDay, leapDay),
                TemporalValidationRules.pastOrPresentLocalDate(FIXED)));
        assertEquals(leapDay, read(1, "DATE_VAL", LocalDate.class));
        assertEquals(leapDay, read(2, "DATE_VAL", LocalDate.class));
    }

    /** A date beyond its range or clock boundary is rejected before insertion. */
    @Test
    void calendarDateRulesShouldRejectFutureDates() throws SQLException {
        assertRejected(1, "DATE_VAL", SqlParameter.required("date", Date.valueOf("2024-03-01"),
                Types.DATE, TemporalValidationRules.pastOrPresentSqlDate(FIXED)));
        assertRejected(2, "DATE_VAL", SqlParameter.required("date", LocalDate.of(2024, 3, 1),
                Types.DATE, TemporalValidationRules.pastOrPresentLocalDate(FIXED)));
    }

    /** Local wall-clock comparisons preserve nanosecond precision in H2 TIMESTAMP(9). */
    @Test
    void localDateTimeRulesShouldPersistInclusiveBoundary() throws SQLException {
        LocalDateTime local = LocalDateTime.now(FIXED);
        insert(1, "LOCAL_TS", SqlParameter.required("eventTime", local, Types.TIMESTAMP,
                ValidationRules.range(local.minusNanos(1), local),
                TemporalValidationRules.pastOrPresentLocalDateTime(FIXED)));
        assertEquals(local, read(1, "LOCAL_TS", LocalDateTime.class));
        assertRejected(2, "LOCAL_TS", SqlParameter.required("eventTime", local.plusNanos(1),
                Types.TIMESTAMP, TemporalValidationRules.pastOrPresentLocalDateTime(FIXED)));
    }

    /** Offset-aware comparisons accept equivalent instants, even when offsets differ. */
    @Test
    void offsetDateTimeRulesShouldPersistEquivalentInstant() throws SQLException {
        OffsetDateTime localOffset = NOW.atOffset(ZoneOffset.ofHoursMinutes(5, 30));
        OffsetDateTime utc = NOW.atOffset(ZoneOffset.UTC);
        insert(1, "OFFSET_TS", SqlParameter.required("eventTime", localOffset,
                Types.TIMESTAMP_WITH_TIMEZONE, TemporalValidationRules.offsetDateTimeRange(utc, utc),
                TemporalValidationRules.pastOrPresentOffsetDateTime(FIXED)));
        assertEquals(NOW, read(1, "OFFSET_TS", OffsetDateTime.class).toInstant());
        assertRejected(2, "OFFSET_TS", SqlParameter.required("eventTime", utc.plusNanos(1),
                Types.TIMESTAMP_WITH_TIMEZONE, TemporalValidationRules.pastOrPresentOffsetDateTime(FIXED)));
    }

    /**
     * Instant validation works independently of the driver; explicitly map the
     * validated value to the JDBC-standard OffsetDateTime representation.
     */
    @Test
    void instantValidationShouldComposeWithExplicitJdbcMapping() throws SQLException {
        ValidationRule<Instant> rule = TemporalValidationRules.pastOrPresentInstant(FIXED);
        assertTrue(rule.isValid(NOW));
        assertFalse(rule.isValid(NOW.plusNanos(1)));
        insert(1, "OFFSET_TS", SqlParameter.required("eventTime", NOW.atOffset(ZoneOffset.UTC),
                Types.TIMESTAMP_WITH_TIMEZONE,
                TemporalValidationRules.pastOrPresentOffsetDateTime(FIXED)));
        assertEquals(NOW, read(1, "OFFSET_TS", OffsetDateTime.class).toInstant());
    }

    /** A nullable parameter bypasses rules for null and persists SQL NULL in each column. */
    @Test
    void nullableParametersShouldPersistSqlNullAcrossValueFamilies() throws SQLException {
        insert(1, "LONG_VAL, AMOUNT, CODE, PAYLOAD, DATE_VAL, LOCAL_TS, OFFSET_TS",
                SqlParameter.nullable("idValue", (Long) null, Types.BIGINT, ValidationRules.positive()),
                SqlParameter.nullable("amount", (BigDecimal) null, Types.DECIMAL, ValidationRules.decimalFits(5, 2)),
                SqlParameter.nullable("code", (String) null, Types.VARCHAR, ValidationRules.digits()),
                SqlParameter.nullable("payload", (byte[]) null, Types.VARBINARY, ValidationRules.notEmptyBytes()),
                SqlParameter.nullable("date", (LocalDate) null, Types.DATE, TemporalValidationRules.pastLocalDate(FIXED)),
                SqlParameter.nullable("time", (LocalDateTime) null, Types.TIMESTAMP, TemporalValidationRules.pastLocalDateTime(FIXED)),
                SqlParameter.nullable("offset", (OffsetDateTime) null, Types.TIMESTAMP_WITH_TIMEZONE,
                        TemporalValidationRules.futureOffsetDateTime(FIXED)));
        assertTrue(recordExists(1));
        assertNull(read(1, "LONG_VAL", Long.class));
        assertNull(read(1, "AMOUNT", BigDecimal.class));
        assertNull(read(1, "CODE", String.class));
        assertNull(read(1, "PAYLOAD", byte[].class));
        assertNull(read(1, "DATE_VAL", LocalDate.class));
        assertNull(read(1, "LOCAL_TS", LocalDateTime.class));
        assertNull(read(1, "OFFSET_TS", OffsetDateTime.class));
    }

    /** Required null and invalid non-null optional values both fail before execution. */
    @Test
    void requiredAndNullableShouldRetainExistingSemantics() throws SQLException {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> insert(1, "LONG_VAL", SqlParameter.required("number", (Long) null,
                        Types.BIGINT, ValidationRules.positive())));
        assertEquals("number must not be null", exception.getMessage());
        assertFalse(recordExists(1));
        assertRejected(2, "AMOUNT", SqlParameter.nullable("amount", new BigDecimal("1000"),
                Types.DECIMAL, ValidationRules.decimalFits(5, 2)));
        insert(3, "AMOUNT", SqlParameter.nullable("amount", new BigDecimal("12.34"),
                Types.DECIMAL, ValidationRules.decimalFits(5, 2)));
        assertEquals(new BigDecimal("12.34"), read(3, "AMOUNT", BigDecimal.class));
    }

    /** An invalid amount during UPDATE leaves the previously persisted row unchanged. */
    @Test
    void invalidUpdateShouldLeaveExistingRowUnchanged() throws SQLException {
        BigDecimal original = new BigDecimal("12.34");
        insert(1, "AMOUNT", SqlParameter.required("amount", original, Types.DECIMAL));
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE SAMPLE_DATA SET AMOUNT = ? WHERE ID = ?")) {
            assertThrows(IllegalArgumentException.class, () -> {
                PreparedStatementBinder.bind(statement,
                        SqlParameter.required("amount", new BigDecimal("12.345"), Types.DECIMAL,
                                ValidationRules.decimalFits(5, 2)),
                        SqlParameter.required("id", 1, Types.INTEGER));
                statement.executeUpdate();
            });
        }
        assertEquals(original, read(1, "AMOUNT", BigDecimal.class));
    }

    /** Confirms invalid candidates raise a validation exception and create no database row. */
    private void assertRejected(int id, String column, SqlParameter<?> parameter) throws SQLException {
        assertThrows(IllegalArgumentException.class, () -> insert(id, column, parameter));
        assertFalse(recordExists(id));
    }

    /**
     * Inserts values through the production binder. Column names are fixed
     * constants supplied by these tests, never untrusted runtime input.
     */
    private void insert(int id, String columns, SqlParameter<?>... parameters) throws SQLException {
        StringBuilder sql = new StringBuilder("INSERT INTO SAMPLE_DATA (ID, ")
                .append(columns).append(") VALUES (?");
        for (int i = 0; i < parameters.length; i++) {
            sql.append(", ?");
        }
        sql.append(")");
        SqlParameter<?>[] all = new SqlParameter<?>[parameters.length + 1];
        all[0] = SqlParameter.required("id", id, Types.INTEGER);
        System.arraycopy(parameters, 0, all, 1, parameters.length);
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            PreparedStatementBinder.bind(statement, all);
            assertEquals(1, statement.executeUpdate());
        }
    }

    /** Reads a typed value using the JDBC driver and checks SQL NULL explicitly. */
    private <T> T read(int id, String column, Class<T> type) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT " + column + " FROM SAMPLE_DATA WHERE ID = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                T value = result.getObject(1, type);
                assertEquals(value == null, result.wasNull());
                return value;
            }
        }
    }

    /** Queries database state independently of the INSERT/UPDATE path. */
    private boolean recordExists(int id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT COUNT(*) FROM SAMPLE_DATA WHERE ID = ?")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getInt(1) > 0;
            }
        }
    }
}

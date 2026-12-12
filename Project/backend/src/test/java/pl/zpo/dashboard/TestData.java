package pl.zpo.dashboard;

import pl.zpo.dashboard.org.Department;

import java.time.Instant;

/**
 * Fabryka danych testowych z deterministycznym czasem bazowym.
 * Rozbudowuj ją o pomocnicze metody dla kolejnych encji (User, Absence, DeputyAssignment).
 */
public final class TestData {

    // Pełne sekundy eliminują różnice precyzji między Instant (ns) a PostgreSQL TIMESTAMPTZ (us).
    public static final Instant DEFAULT_INSTANT = Instant.parse("2026-01-15T08:00:00Z");

    private TestData() {
    }

    public static Department department(String name) {
        return new Department(name, DEFAULT_INSTANT);
    }

    public static Department department(String name, Instant createdAt) {
        return new Department(name, createdAt);
    }
}

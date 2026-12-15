package pl.zpo.dashboard;

import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.availability.Absence;
import pl.zpo.dashboard.availability.AbsenceType;
import pl.zpo.dashboard.org.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * Fabryka danych testowych z deterministycznym czasem bazowym.
 * Rozbudowuj ją o pomocnicze metody dla kolejnych encji (User, Absence,
 * DeputyAssignment).
 */
public final class TestData {

  // Pełne sekundy eliminują różnice precyzji między Instant (ns) a PostgreSQL
  // TIMESTAMPTZ (us).
  public static final Instant DEFAULT_INSTANT = Instant.parse("2026-01-01T08:00:00Z");
  public static final LocalDate DEFAULT_ABSENCE_START = LocalDate.parse("2026-01-02");
  public static final LocalDate DEFAULT_ABSENCE_END = LocalDate.parse("2026-01-09");

  private TestData() {
  }

  public static Department department(String name) {
    return new Department(name, DEFAULT_INSTANT);
  }

  public static Department department(String name, Instant createdAt) {
    return new Department(name, createdAt);
  }


  public static User user(String username, Department department,
                          @Nullable User supervisor, Set<Role> roles) {
    return new User(username, "hash", "Jan", "Kowalski",
        department, supervisor, roles,
        DEFAULT_INSTANT);
  }


  public static User user(String username, Department department,
                          @Nullable User supervisor, Role role) {
    var roles = new HashSet<Role>();
    roles.add(role);
    return new User(username, "hash", "Jan", "Kowalski",
        department, supervisor, roles,
        DEFAULT_INSTANT);
  }


  public static User user(String username) {
    var roles = new HashSet<Role>();
    var department = department("Produkcja");
    roles.add(Role.EMPLOYEE);
    return new User(username, "hash", "Jan", "Kowalski",
        department, null, roles,
        DEFAULT_INSTANT);
  }

  public static User user(String username, Set<Role> roles) {
    var department = department("Produkcja");
    return new User(username, "hash", "Jan", "Kowalski",
        department, null, roles,
        DEFAULT_INSTANT);
  }

  public static Absence absence(User user) {
    return new Absence(user, AbsenceType.VACATION, DEFAULT_ABSENCE_START,
        DEFAULT_ABSENCE_END, DEFAULT_INSTANT);
  }
  public static Absence absence(User user, int numberOfDays) {
    return new Absence(user, AbsenceType.VACATION, DEFAULT_ABSENCE_START,
        DEFAULT_ABSENCE_START.plusDays(numberOfDays), DEFAULT_INSTANT);
  }

}

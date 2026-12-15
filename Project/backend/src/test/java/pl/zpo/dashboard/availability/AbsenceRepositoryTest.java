package pl.zpo.dashboard.availability;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;
import pl.zpo.dashboard.org.*;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AbsenceRepositoryTest extends AbstractIntegrationTest {
  @Autowired
  private UserRepository userRepository;

  @Autowired
  private AbsenceRepository absenceRepository;

  @Autowired
  private DepartmentRepository departmentRepository;

  @Test
  void shouldIgnoreDateNotInRange() {
    // Arrange
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User user = userRepository.save(TestData.user("jankowalski", department, null,
        Role.EMPLOYEE));
    User otherUser = userRepository.save(TestData.user("annanowak", department, null,
        Role.EMPLOYEE));
    Absence absence = absenceRepository.save(TestData.absence(user));


    // Assert
    assertThat(user.getId()).isNotNull();
    assertThat(otherUser.getId()).isNotNull();

    // Dni poza zakresem
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START.minusDays(1))).isFalse();
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_END.plusDays(1))).isFalse();

    // Dni z zakresu
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START)).isTrue();
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_END)).isTrue();
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START.plusDays(1))).isTrue();

    // Izolacja względem pracownika
    assertThat(absenceRepository.existsActiveOnDate(otherUser.getId(),
        TestData.DEFAULT_ABSENCE_START)).isFalse();

    assertThat(absenceRepository.findActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START)).containsExactly(absence);
  }

  @Test
  void shouldFindOneDayAbsence() {
    // Arrange
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User user = userRepository.save(TestData.user("jankowalski", department, null,
        Role.EMPLOYEE));
    absenceRepository.save(TestData.absence(user, 0));

    // Assert
    assertThat(user.getId()).isNotNull();
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START)).isTrue();

    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START.plusDays(1))).isFalse();
    assertThat(absenceRepository.existsActiveOnDate(user.getId(),
        TestData.DEFAULT_ABSENCE_START.minusDays(1))).isFalse();
  }

  @Test
  void shouldThrowWhenStartDateAfterEndDate() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User user = userRepository.save(TestData.user("jankowalski", department, null,
        Role.EMPLOYEE));
    assertThatThrownBy(() -> TestData.absence(user, -1))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest(name = "[{index}] zakres {0}..{1} -> overlaps={2}")
  @CsvSource({
      // Całkowicie poza zakresem nieobecności (2026-05-10 .. 2026-05-15)
      "2026-05-01, 2026-05-09, false",
      "2026-05-16, 2026-05-20, false",

      // Styk dokładnie jednym dniem na lewej i prawej granicy (granice włączne)
      "2026-05-05, 2026-05-10, true",
      "2026-05-15, 2026-05-20, true",

      // Częściowe nachodzenie z lewej oraz z prawej strony
      "2026-05-08, 2026-05-12, true",
      "2026-05-13, 2026-05-18, true",

      // Zakres zawarty wewnątrz nieobecności oraz szerszy od niej
      "2026-05-11, 2026-05-14, true",
      "2026-05-01, 2026-05-31, true",

      // Zakres jednodniowy na obu granicach
      "2026-05-10, 2026-05-10, true",
      "2026-05-15, 2026-05-15, true"
  })
  void shouldDetectOverlappingDateRanges(LocalDate otherStart, LocalDate otherEnd, boolean expectedOverlap) {
    // Arrange
    User employee = TestData.user("jan.kowalski");
    Absence absence = new Absence(
        employee,
        AbsenceType.VACATION,
        LocalDate.of(2026, 5, 10),
        LocalDate.of(2026, 5, 15),
        TestData.DEFAULT_INSTANT
    );

    // Act
    boolean actualOverlap = absence.overlaps(otherStart, otherEnd);

    // Assert
    assertThat(actualOverlap).isEqualTo(expectedOverlap);
  }

  @Test
  void shouldThrowWhenOtherEndIsBeforeOtherStart() {
    // Arrange
    Absence absence = new Absence(
        TestData.user("jan.kowalski"),
        AbsenceType.VACATION,
        LocalDate.of(2026, 5, 10),
        LocalDate.of(2026, 5, 15),
        TestData.DEFAULT_INSTANT
    );
    LocalDate invalidStart = LocalDate.of(2026, 5, 14);
    LocalDate invalidEnd = LocalDate.of(2026, 5, 12);

    // Act & Assert
    assertThatThrownBy(() -> absence.overlaps(invalidStart, invalidEnd))
        .isInstanceOf(IllegalArgumentException.class);
  }

}

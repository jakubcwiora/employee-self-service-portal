package pl.zpo.dashboard.workflow.approver;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AbsencePeriodTest {
  private static final LocalDate DAY = LocalDate.of(2026, 3, 10);

  static Stream<Arguments> firstAvailableDayCases() {
    return Stream.of(
        Arguments.of(
            "Pusta lista",
            List.of(),
            DAY
        ),
        Arguments.of(
            "Pojedynczy okres",
            List.of(
                new AbsencePeriod(DAY.minusDays(2), DAY.plusDays(3))
            ),
            DAY.plusDays(4)
        ),
        Arguments.of(
            "Przyległe okresy",
            List.of(
                new AbsencePeriod(DAY.minusDays(2), DAY.plusDays(3)),
                new AbsencePeriod(DAY.plusDays(4), DAY.plusDays(7))
            ),
            DAY.plusDays(8)
        ),
        Arguments.of(
            "Odwrotna kolejność",
            List.of(
                new AbsencePeriod(DAY.plusDays(4), DAY.plusDays(7)),
                new AbsencePeriod(DAY.minusDays(2), DAY.plusDays(3))
            ),
            DAY.plusDays(8)
        ),
        Arguments.of(
            "Pokrywające się okresy",
            List.of(
                new AbsencePeriod(DAY.plusDays(-5), DAY.plusDays(5)),
                new AbsencePeriod(DAY.minusDays(2), DAY.plusDays(3))
            ),
            DAY.plusDays(6)
        ),
        Arguments.of(
            "Dzień przerwy między okresami",
            List.of(
                new AbsencePeriod(DAY.minusDays(2), DAY.plusDays(3)),
                new AbsencePeriod(DAY.plusDays(5), DAY.plusDays(8))
            ),
            DAY.plusDays(4)
        )
    );
  }


  @ParameterizedTest(name = "{0}")
  @MethodSource("firstAvailableDayCases")
  void shouldReturnFirstAvailableDayFrom(
      String description,
      List<AbsencePeriod> periods,
      LocalDate expected) {
    assertThat(AbsencePeriod.firstAvailableDayFrom(periods, DAY))
        .isEqualTo(expected);
  }
}

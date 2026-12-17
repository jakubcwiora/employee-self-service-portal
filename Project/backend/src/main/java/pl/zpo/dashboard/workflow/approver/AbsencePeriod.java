package pl.zpo.dashboard.workflow.approver;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Gatherers;

/**
 * Domknięty przedział nieobecności ({@code start..end} włącznie).
 */
public record AbsencePeriod(LocalDate start, LocalDate end) {

  public AbsencePeriod {
    Objects.requireNonNull(start, "Data początku okresu jest wymagana.");
    Objects.requireNonNull(end, "Data końca okresu jest wymagana.");
    if (end.isBefore(start)) {
      throw new IllegalArgumentException("Data końca okresu nie może być wcześniejsza " +
          "niż początek.");
    }
  }

  public boolean covers(LocalDate day) {
    Objects.requireNonNull(day, "Dzień do sprawdzenia jest wymagany.");
    return !day.isBefore(start) && !day.isAfter(end);
  }

  //     — pierwszy dzień >= day nieobjęty żadnym okresem (przyległe i nakładające się
  //     sklejamy, D-13).
  public static LocalDate firstAvailableDayFrom(List<AbsencePeriod> periods,
                                                LocalDate day) {
    return periods.stream()
        .filter(p -> !p.end().isBefore(day))
        .sorted(Comparator.comparing(AbsencePeriod::start))
        .gather(Gatherers.fold(
            () -> day,
            (candidate, period) ->
                period.covers(candidate) ? period.end().plusDays(1) : candidate
        ))
        .findFirst()
        .orElse(day);
  }
}

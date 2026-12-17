package pl.zpo.dashboard.workflow.approver;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Prosty fake portu {@link AvailabilityCalendar} w pamięci dla testów jednostkowych.
 */
final class InMemoryAvailabilityCalendar implements AvailabilityCalendar {

  private final Map<Long, List<AbsencePeriod>> absences = new HashMap<>();

  InMemoryAvailabilityCalendar addAbsence(long userId, LocalDate start, LocalDate end) {
    absences.computeIfAbsent(userId, ignored -> new ArrayList<>())
        .add(new AbsencePeriod(start, end));
    return this;
  }

  @Override
  public List<AbsencePeriod> findAbsencesEndingOnOrAfter(long userId, LocalDate day) {
    return absences.getOrDefault(userId, List.of()).stream()
        .filter(period -> !period.end().isBefore(day))
        .toList();
  }
}

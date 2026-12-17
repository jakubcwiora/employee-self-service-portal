package pl.zpo.dashboard.workflow.approver;

import org.springframework.stereotype.Component;
import pl.zpo.dashboard.availability.Absence;
import pl.zpo.dashboard.availability.AbsenceRepository;

import java.time.LocalDate;
import java.util.List;

@Component
public class JpaAvailabilityCalendar implements AvailabilityCalendar{

  private final AbsenceRepository absenceRepository;

  public JpaAvailabilityCalendar(AbsenceRepository absenceRepository) {
    this.absenceRepository = absenceRepository;
  }

  @Override
  public List<AbsencePeriod> findAbsencesEndingOnOrAfter(long userId, LocalDate day) {
    return absenceRepository.findEndingOnOrAfter(userId,day)
        .stream().map(this::toAbsencePeriod).toList();
  }

  private AbsencePeriod toAbsencePeriod(Absence absence){
    return new AbsencePeriod(absence.getStartDate(), absence.getEndDate());
  }
}

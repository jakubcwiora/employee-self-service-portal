package pl.zpo.dashboard.workflow.approver;

import java.time.LocalDate;
import java.util.List;

/**
 * Port dostępu do nieobecności pracowników.
 * Zwraca nieobecności kończące się w dniu {@code day} lub później (wystarcza na sprawdzenie
 * dostępności w dniu {@code day} i wyliczenie daty powrotu w D2).
 */
public interface AvailabilityCalendar {

  List<AbsencePeriod> findAbsencesEndingOnOrAfter(long userId, LocalDate day);
}

package pl.zpo.dashboard.workflow.approver;

import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.org.Role;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Wynik wyznaczenia akceptującego kroku.
 * W zadaniu D4 dochodzi drugi wariant: {@code QueuedForRole}.
 */
public sealed interface Resolution permits Resolution.AssignedToPerson,
    Resolution.QueuedForRole {

  /**
   * Pominięci kandydaci w kolejności sprawdzania (ślad do historii).
   */
  List<Skipped> skipped();

  /**
   * Przewidywana data powrotu przy braku dostępnych osób albo {@code null}.
   */
  @Nullable LocalDate expectedReturnDate();

  /**
   * Podstawa przypisania kroku do wyznaczonej osoby.
   */
  enum Basis {
    TARGET,
    DEPUTY,
    ESCALATION,
    NO_ONE_AVAILABLE
  }

  /**
   * Powód pominięcia kandydata (bez typu nieobecności — D-13). W D3 dochodzi REQUESTER.
   */
  enum SkipReason {
    ABSENT,
    INACTIVE,
    REQUESTER
  }

  /**
   * Pojedynczy wpis w śladzie przekierowań.
   */
  record Skipped(long userId, SkipReason reason) {
    public Skipped {
      Objects.requireNonNull(reason, "Powód pominięcia jest wymagany.");
    }
  }

  /**
   * Krok przypisany jednej konkretnej osobie.
   *
   * @param approverId         kto faktycznie decyduje
   * @param basis              podstawa przypisania (cel, zastępca, eskalacja, nikt
   *                           niedostępny)
   * @param onBehalfOfId       cel kroku, którego krok przejęto ({@code null} dla
   *                           TARGET i NO_ONE_AVAILABLE)
   * @param skipped            ślad pominiętych kandydatów (kopia niezmienna)
   * @param expectedReturnDate przewidywana data powrotu celu przy NO_ONE_AVAILABLE
   *                           (inaczej {@code null})
   */
  record AssignedToPerson(
      long approverId,
      Basis basis,
      @Nullable Long onBehalfOfId,
      List<Skipped> skipped,
      @Nullable LocalDate expectedReturnDate
  ) implements Resolution {

    public AssignedToPerson {
      Objects.requireNonNull(basis, "Podstawa przypisania jest wymagana.");
      skipped = List.copyOf(skipped);
    }
  }

  record QueuedForRole(Role role, List<Long> eligibleApproverIds, List<Skipped> skipped,
                       @Nullable LocalDate expectedReturnDate) implements Resolution {
    public QueuedForRole {
      Objects.requireNonNull(role, "Rola obsługująca wniosek jest wymagana.");
      skipped = List.copyOf(skipped);
      eligibleApproverIds = List.copyOf(eligibleApproverIds);
    }
  }
}

package pl.zpo.dashboard.workflow.approver;

import pl.zpo.dashboard.org.Role;

import java.util.Objects;

/**
 * Cel kroku ścieżki akceptacji: konkretna osoba albo kolejka roli (D-03).
 * <p>
 * Typ zamknięty: kompilator zna wszystkie podtypy, więc {@code switch} po celu
 * bez gałęzi {@code default} jest wyczerpujący.
 */
public sealed interface StepTarget permits StepTarget.Person, StepTarget.RoleQueue {

  /**
   * Krok przypisany imiennie (np. bezpośredni przełożony na ścieżce domyślnej).
   */
  record Person(long userId) implements StepTarget {
  }

  /**
   * Krok przypisany do roli: decyduje dowolny uprawniony członek (np. Kadry, Zarząd).
   */
  record RoleQueue(Role role) implements StepTarget {

    public RoleQueue {
      Objects.requireNonNull(role, "Rola kroku jest wymagana.");
    }
  }
}

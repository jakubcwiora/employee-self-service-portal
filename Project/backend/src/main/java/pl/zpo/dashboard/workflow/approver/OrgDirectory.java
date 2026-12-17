package pl.zpo.dashboard.workflow.approver;

import pl.zpo.dashboard.org.Role;

import java.util.List;
import java.util.Optional;

/**
 * Port dostępu do struktury organizacyjnej i przypisań zastępców.
 * W D5 implementuje go adapter JPA na repozytoriach ze Sprintu 1.
 */
public interface OrgDirectory {

  /** Zastępca przypisany z priorytetem (D-09). */
  record Deputy(long deputyId, int priority) {
    public Deputy {
      if (priority <= 0) {
        throw new IllegalArgumentException("Priorytet zastępcy musi być większy od zera.");
      }
    }
  }

  Optional<OrgPerson> findPerson(long userId);

  List<Deputy> findDeputies(long principalId);

  List<OrgPerson> findMembers(Role role);
}

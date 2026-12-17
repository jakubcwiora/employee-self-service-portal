package pl.zpo.dashboard.workflow.approver;

import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.org.Role;

import java.util.Objects;
import java.util.Set;

/**
 * Widok osoby w strukturze organizacyjnej, potrzebny do wyznaczenia akceptującego.
 * <p>
 * Rekord zamiast encji {@code User}: niezmienny, porównywany po wartości, bez relacji LAZY.
 * {@code long id} gwarantuje typem, że to osoba zapisana w bazie.
 */
public record OrgPerson(long id, @Nullable Long supervisorId, Set<Role> roles, boolean active) {

  public OrgPerson {
    roles = Set.copyOf(roles);
    if (supervisorId != null && supervisorId.longValue() == id) {
      throw new IllegalArgumentException("Użytkownik nie może być swoim własnym przełożonym.");
    }
  }

  public boolean hasRole(Role role) {
    Objects.requireNonNull(role, "Rola jest wymagana.");
    return roles.contains(role);
  }

}

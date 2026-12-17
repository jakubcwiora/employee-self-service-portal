package pl.zpo.dashboard.workflow.approver;

import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.org.Role;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Prosty fake portu {@link OrgDirectory} w pamięci dla szybkich testów jednostkowych.
 */
final class InMemoryOrgDirectory implements OrgDirectory {

  private final Map<Long, OrgPerson> people = new HashMap<>();
  private final Map<Long, List<Deputy>> deputies = new HashMap<>();

  InMemoryOrgDirectory addPerson(long id, @Nullable Long supervisorId, Role... extraRoles) {
    Set<Role> roles = new HashSet<>(List.of(extraRoles));
    roles.add(Role.EMPLOYEE);
    people.put(id, new OrgPerson(id, supervisorId, roles, true));
    return this;
  }

  InMemoryOrgDirectory deactivate(long id) {
    OrgPerson person = people.get(id);
    if (person == null) {
      throw new IllegalArgumentException("Nieznana osoba o id " + id);
    }
    people.put(id, new OrgPerson(person.id(), person.supervisorId(), person.roles(), false));
    return this;
  }

  InMemoryOrgDirectory addDeputy(long principalId, long deputyId, int priority) {
    deputies.computeIfAbsent(principalId, ignored -> new ArrayList<>())
        .add(new Deputy(deputyId, priority));
    return this;
  }

  InMemoryOrgDirectory clearDeputies(long principalId) {
    deputies.remove(principalId);
    return this;
  }

  @Override
  public Optional<OrgPerson> findPerson(long userId) {
    return Optional.ofNullable(people.get(userId));
  }

  @Override
  public List<Deputy> findDeputies(long principalId) {
    return List.copyOf(deputies.getOrDefault(principalId, List.of()));
  }

  @Override
  public List<OrgPerson> findMembers(Role role) {
    return people.values().stream()
        .filter(person -> person.hasRole(role))
        .toList();
  }
}

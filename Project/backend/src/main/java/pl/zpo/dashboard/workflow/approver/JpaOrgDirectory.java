package pl.zpo.dashboard.workflow.approver;

import org.springframework.stereotype.Component;
import pl.zpo.dashboard.availability.DeputyAssignment;
import pl.zpo.dashboard.availability.DeputyAssignmentRepository;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.org.UserRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class JpaOrgDirectory implements OrgDirectory {

  private final UserRepository userRepository;
  private final DeputyAssignmentRepository deputyAssignmentRepository;

  public JpaOrgDirectory(UserRepository userRepository,
      DeputyAssignmentRepository deputyAssignmentRepository) {
    this.userRepository = userRepository;
    this.deputyAssignmentRepository = deputyAssignmentRepository;
  }

  @Override
  public Optional<OrgPerson> findPerson(long userId) {
    return userRepository.findWithRolesAndSupervisorById(userId).map(this::toOrgPerson);
  }

  @Override
  public List<Deputy> findDeputies(long principalId) {
    return deputyAssignmentRepository.findAllByPrincipal_IdOrderByPriorityAsc(principalId)
        .stream().map(this::toDeputy).toList();
  }

  @Override
  public List<OrgPerson> findMembers(Role role) {
    return userRepository.findAllWithRolesByRole(role)
        .stream().map(this::toOrgPerson).toList();
  }

  private OrgPerson toOrgPerson(User user) {
    long id = Objects.requireNonNull(user.getId(), "Zapisany użytkownik musi mieć id.");
    User supervisor = user.getSupervisor();
    Long supervisorId = supervisor != null ? supervisor.getId() : null;
    return new OrgPerson(id, supervisorId, user.getRoles(), user.isActive());
  }

  private Deputy toDeputy(DeputyAssignment deputyAssignment) {
    long id = Objects.requireNonNull(deputyAssignment.getDeputy().getId(),
        "Zapisany użytkownik " + "musi mieć id.");
    return new Deputy(id, deputyAssignment.getPriority());
  }
}

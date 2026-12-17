package pl.zpo.dashboard.availability;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;
import pl.zpo.dashboard.org.Department;
import pl.zpo.dashboard.org.DepartmentRepository;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.org.UserRepository;

import java.util.List;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeputyAssignmentRepositoryTest extends AbstractIntegrationTest {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private DeputyAssignmentRepository deputyAssignmentRepository;

  @Autowired
  private DepartmentRepository departmentRepository;

  @Test
  void shouldReturnDeputiesInPriorityOrderWithLoadedDeputy() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User manager = userRepository.save(TestData.user("jankowalski", department, null, Role.DEPARTMENT_MANAGER));
    User deputy1 = userRepository.save(TestData.user("annanowak", department, null, Role.BOARD));
    User deputy2 = userRepository.save(TestData.user("januszborek", department, null, Role.BOARD));

    DeputyAssignment assignment2 = deputyAssignmentRepository.save(
        new DeputyAssignment(manager, deputy2, 2, TestData.DEFAULT_INSTANT));
    DeputyAssignment assignment1 = deputyAssignmentRepository.save(
        new DeputyAssignment(manager, deputy1, 1, TestData.DEFAULT_INSTANT));

    List<DeputyAssignment> found = deputyAssignmentRepository.findAllByPrincipal_IdOrderByPriorityAsc(
        Objects.requireNonNull(manager.getId()));

    assertThat(found)
        .containsExactly(assignment1, assignment2)
        .extracting(assignment -> assignment.getDeputy().getUsername())
        .containsExactly("annanowak", "januszborek");
  }

  @Test
  void shouldThrowOnDuplicateDeputyWithDifferentPriority() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User manager = userRepository.save(TestData.user("jankowalski", department, null, Role.DEPARTMENT_MANAGER));
    User deputy = userRepository.save(TestData.user("annanowak", department, null, Role.BOARD));

    deputyAssignmentRepository.save(new DeputyAssignment(manager, deputy, 2, TestData.DEFAULT_INSTANT));

    assertThatThrownBy(() -> deputyAssignmentRepository.saveAndFlush(
        new DeputyAssignment(manager, deputy, 1, TestData.DEFAULT_INSTANT)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldThrowOnDuplicatePriorityForSamePrincipal() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User manager = userRepository.save(TestData.user("jankowalski", department, null, Role.DEPARTMENT_MANAGER));
    User deputy1 = userRepository.save(TestData.user("annanowak", department, null, Role.BOARD));
    User deputy2 = userRepository.save(TestData.user("januszborek", department, null, Role.BOARD));

    deputyAssignmentRepository.save(new DeputyAssignment(manager, deputy2, 1, TestData.DEFAULT_INSTANT));

    assertThatThrownBy(() -> deputyAssignmentRepository.saveAndFlush(
        new DeputyAssignment(manager, deputy1, 1, TestData.DEFAULT_INSTANT)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldAllowSameDeputyForTwoDifferentPrincipalsWithLoadedPrincipal() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User manager1 = userRepository.save(TestData.user("kierownik1", department, null, Role.DEPARTMENT_MANAGER));
    User manager2 = userRepository.save(TestData.user("kierownik2", department, null, Role.DEPARTMENT_MANAGER));
    User sharedDeputy = userRepository.save(TestData.user("zastepca", department, null, Role.BOARD));

    DeputyAssignment first = deputyAssignmentRepository.save(
        new DeputyAssignment(manager1, sharedDeputy, 1, TestData.DEFAULT_INSTANT));
    DeputyAssignment second = deputyAssignmentRepository.save(
        new DeputyAssignment(manager2, sharedDeputy, 1, TestData.DEFAULT_INSTANT));

    List<DeputyAssignment> found = deputyAssignmentRepository.findAllByDeputy_Id(
        Objects.requireNonNull(sharedDeputy.getId()));

    assertThat(found)
        .containsExactlyInAnyOrder(first, second)
        .extracting(assignment -> assignment.getPrincipal().getUsername())
        .containsExactlyInAnyOrder("kierownik1", "kierownik2");
  }

  @Test
  void shouldThrowOnSelfDeputyAssignment() {
    Department department = departmentRepository.save(TestData.department("Produkcja"));
    User manager = userRepository.save(TestData.user("jankowalski", department, null, Role.DEPARTMENT_MANAGER));
    User deputy = userRepository.save(TestData.user("annanowak", department, null, Role.BOARD));

    assertThatThrownBy(() -> new DeputyAssignment(manager, manager, 1, TestData.DEFAULT_INSTANT))
        .isInstanceOf(IllegalArgumentException.class);

    DeputyAssignment assignment = new DeputyAssignment(manager, deputy, 1, TestData.DEFAULT_INSTANT);
    assertThatThrownBy(() -> assignment.assignDeputy(manager, TestData.DEFAULT_INSTANT))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, -100})
  void shouldThrowOnNonPositivePriority(int invalidPriority) {
    User manager = TestData.user("jankowalski");
    User deputy = TestData.user("annanowak");

    assertThatThrownBy(() -> new DeputyAssignment(manager, deputy, invalidPriority, TestData.DEFAULT_INSTANT))
        .isInstanceOf(IllegalArgumentException.class);
  }
}

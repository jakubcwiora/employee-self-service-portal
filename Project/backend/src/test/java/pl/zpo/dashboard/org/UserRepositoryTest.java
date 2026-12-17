package pl.zpo.dashboard.org;

import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserRepositoryTest extends AbstractIntegrationTest {

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private DepartmentRepository departmentRepository;

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Test
  void shouldSaveAndFindByUsernameWithRolesAndDepartment() {
    Department humanResources = departmentRepository.save(TestData.department("Kadry"));
    User saved = userRepository.save(TestData.user(
        "jan.kowalski", humanResources, null, Set.of(Role.EMPLOYEE, Role.HR)));

    assertThat(saved.getId()).isNotNull();

    User reloaded = userRepository.findByUsernameIgnoreCase("JAN.KOWALSKI").orElseThrow();
    assertThat(reloaded).isEqualTo(saved);
    assertThat(reloaded.getDepartment().getName()).isEqualTo("Kadry");
    assertThat(reloaded.getRoles()).containsExactlyInAnyOrder(Role.EMPLOYEE, Role.HR);
    assertThat(userRepository.existsByUsernameIgnoreCase("JAN.KOWALSKI")).isTrue();
    assertThat(userRepository.existsByUsernameIgnoreCase("nieistnieje")).isFalse();

    List<String> rawRolesInDb = jdbcTemplate.queryForList(
        "SELECT role FROM user_roles WHERE user_id = ?", String.class, saved.getId());
    assertThat(rawRolesInDb).containsExactlyInAnyOrder("EMPLOYEE", "HR");
  }

  @Test
  void shouldWalkSupervisorChainFromDatabase() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    Department humanResources = departmentRepository.save(TestData.department("Kadry"));
    Department board = departmentRepository.save(TestData.department("Zarząd"));

    User ceo = userRepository.save(TestData.user("ceo", board, null, Set.of(Role.CEO,
        Role.BOARD)));
    User boardMember = userRepository.save(TestData.user("board_member", board, ceo,
        Role.BOARD));
    User hrManager = userRepository.save(TestData.user("hr_manager", humanResources,
        boardMember, Set.of(Role.DEPARTMENT_MANAGER, Role.HR)));
    User hr = userRepository.save(TestData.user("hr", humanResources, hrManager,
        Role.HR));
    User productionManager = userRepository.save(TestData.user("prod_manager",
        production, boardMember, Role.DEPARTMENT_MANAGER));
    User productionEmployee = userRepository.save(TestData.user("prod_employee",
        production, productionManager, Role.EMPLOYEE));

    User loadedEmployee =
        userRepository.findWithSupervisorById(Objects.requireNonNull(productionEmployee.getId())).orElseThrow();
    User firstSupervisor = loadedEmployee.getSupervisor();
    assertThat(firstSupervisor).isNotNull();
    assertThat(firstSupervisor.getUsername()).isEqualTo("prod_manager");

    User loadedFirst =
        userRepository.findWithSupervisorById(Objects.requireNonNull(firstSupervisor.getId())).orElseThrow();
    User secondSupervisor = loadedFirst.getSupervisor();
    assertThat(secondSupervisor).isNotNull();
    assertThat(secondSupervisor.getUsername()).isEqualTo("board_member");

    User loadedSecond =
        userRepository.findWithSupervisorById(Objects.requireNonNull(secondSupervisor.getId())).orElseThrow();
    User thirdSupervisor = loadedSecond.getSupervisor();
    assertThat(thirdSupervisor).isNotNull();
    assertThat(thirdSupervisor.getUsername()).isEqualTo("ceo");

    User loadedCeo =
        userRepository.findWithSupervisorById(Objects.requireNonNull(thirdSupervisor.getId())).orElseThrow();
    assertThat(loadedCeo.getUsername()).isEqualTo("ceo");
    assertThat(loadedCeo.getSupervisor()).isNull();

    User loadedHr =
        userRepository.findWithSupervisorById(Objects.requireNonNull(hr.getId())).orElseThrow();
    assertThat(loadedHr.getSupervisor()).isNotNull();
    assertThat(loadedHr.getSupervisor().getUsername()).isEqualTo("hr_manager");
  }

  @Test
  @Transactional
  void shouldEquateProxyUsers() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("prod_manager",
        production, null, Role.DEPARTMENT_MANAGER));
    User productionEmployee = userRepository.save(TestData.user("prod_employee",
        production, productionManager, Role.EMPLOYEE));

    entityManager.flush();
    entityManager.clear();

    User loadedEmployee =
        userRepository.findById(Objects.requireNonNull(productionEmployee.getId())).orElseThrow();
    User supervisorProxy = loadedEmployee.getSupervisor();

    assertThat(supervisorProxy).isNotNull();
    assertThat(Hibernate.isInitialized(supervisorProxy)).isFalse();
    assertThat(supervisorProxy).isEqualTo(productionManager);
    assertThat(productionManager).isEqualTo(supervisorProxy);
  }

  @Test
  void shouldThrowWhenDuplicateUsernames() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("jankowalski",
        production, null, Role.DEPARTMENT_MANAGER));

    assertThatThrownBy(() -> userRepository.saveAndFlush(
        TestData.user("jankowalski", production, productionManager, Role.EMPLOYEE)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldThrowWhenDuplicateUsernameDiffersOnlyByCaseAndWhitespace() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("jankowalski",
        production, null, Role.DEPARTMENT_MANAGER));

    assertThatThrownBy(() -> userRepository.saveAndFlush(
        TestData.user("  JanKowalski ", production, productionManager, Role.EMPLOYEE)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void shouldThrowWhenWhitespaceBetweenUsernameCharacters() {
    assertThatThrownBy(() -> TestData.user("jan kowalski"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldThrowWhenCreatedWithNoRoles() {
    assertThatThrownBy(() -> TestData.user("jankowalski", Set.of()))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldThrowWhenSelfSupervisor() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("jankowalski",
        production, null, Role.DEPARTMENT_MANAGER));

    assertThatThrownBy(() -> productionManager.assignSupervisor(productionManager))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void shouldAllowClearingSupervisor() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User manager = userRepository.save(TestData.user("kierownik", production, null,
        Role.DEPARTMENT_MANAGER));
    User employee = userRepository.save(TestData.user("pracownik", production, manager,
        Role.EMPLOYEE));

    employee.assignSupervisor(null);
    userRepository.save(employee);

    User reloaded =
        userRepository.findWithSupervisorById(Objects.requireNonNull(employee.getId())).orElseThrow();
    assertThat(reloaded.getSupervisor()).isNull();
  }

  @Test
  void shouldFindOnlyActiveUsersWithRole() {
    Department humanResources = departmentRepository.save(TestData.department("Kadry"));
    User hr1 = userRepository.save(TestData.user("jankowalski1", humanResources, null,
        Role.HR));
    User hr2 = userRepository.save(TestData.user("jankowalski2", humanResources, null,
        Role.HR));
    User hr3 = userRepository.save(TestData.user("jankowalski3", humanResources, null,
        Role.HR));
    userRepository.save(TestData.user("pracownik1", humanResources, null, Role.EMPLOYEE));

    hr3.deactivate();
    userRepository.save(hr3);

    List<User> activeHr = userRepository.findActiveWithRole(Role.HR);
    assertThat(activeHr)
        .containsExactlyInAnyOrder(hr1, hr2)
        .extracting(User::getUsername)
        .containsExactlyInAnyOrder("jankowalski1", "jankowalski2");
  }
}

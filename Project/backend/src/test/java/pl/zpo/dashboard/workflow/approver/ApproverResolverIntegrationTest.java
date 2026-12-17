package pl.zpo.dashboard.workflow.approver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import pl.zpo.dashboard.AbstractIntegrationTest;
import pl.zpo.dashboard.TestData;
import pl.zpo.dashboard.availability.*;
import pl.zpo.dashboard.org.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

public class ApproverResolverIntegrationTest extends AbstractIntegrationTest {

  @Autowired
  private ApproverResolver approverResolver;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private DepartmentRepository departmentRepository;

  @Autowired
  private DeputyAssignmentRepository deputyAssignmentRepository;

  @Autowired
  private AbsenceRepository absenceRepository;

  private static final LocalDate DAY = LocalDate.of(2026, 3, 10);


  @Test
  void shouldResolveAvailableTarget() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("prod_manager",
        production, null, Role.DEPARTMENT_MANAGER));
    User productionEmployee = userRepository.save(TestData.user("prod_employee",
        production, productionManager, Role.EMPLOYEE));

    assertThat(productionManager.getId()).isNotNull();
    assertThat(productionEmployee.getId()).isNotNull();
    Resolution res =
        approverResolver.resolve(new StepTarget.Person(productionManager.getId()),
            productionEmployee.getId(), DAY);

    assertThat(res).isEqualTo(new Resolution.AssignedToPerson(productionManager.getId()
        , Resolution.Basis.TARGET, null, List.of(), null));
  }

  @Test
  void shouldResolveDeputyWithoutEscalation() {
    Department production = departmentRepository.save(TestData.department("Produkcja"));
    User productionManager = userRepository.save(TestData.user("prod_manager",
        production, null, Role.DEPARTMENT_MANAGER));
    User productionManagerDeputy = userRepository.save(TestData.user(
        "prod_manager_deputy",
        production, null, Role.DEPARTMENT_MANAGER));
    User productionEmployee = userRepository.save(TestData.user("prod_employee",
        production, productionManager, Role.EMPLOYEE));

    assertThat(productionManager.getId()).isNotNull();
    assertThat(productionManagerDeputy.getId()).isNotNull();
    assertThat(productionEmployee.getId()).isNotNull();

    deputyAssignmentRepository.save(new DeputyAssignment(productionManager,
        productionManagerDeputy, 1, TestData.DEFAULT_INSTANT));
    absenceRepository.save(new Absence(productionManager, AbsenceType.SICK_LEAVE,
        DAY.minusDays(1), DAY.plusDays(1), TestData.DEFAULT_INSTANT));


    Resolution res =
        approverResolver.resolve(new StepTarget.Person(productionManager.getId()),
            productionEmployee.getId(), DAY);

    assertThat(res).isEqualTo(new Resolution.AssignedToPerson(productionManagerDeputy.getId()
        , Resolution.Basis.DEPUTY, productionManager.getId(), List.of(
        new Resolution.Skipped(productionManager.getId(), Resolution.SkipReason.ABSENT)
    ), null));
  }

  @Test
  void shouldEscalateToBoardSkippingDirectorDeputyAndStopBeforeCeo() {
    Department boardDept = departmentRepository.save(TestData.department("Zarząd"));
    Department production = departmentRepository.save(TestData.department("Produkcja"));

    User ceo = userRepository.save(TestData.user(
        "ceo", boardDept, null, Set.of(Role.CEO, Role.BOARD)));
    User boardMember = userRepository.save(TestData.user(
        "board_ops", boardDept, ceo, Role.BOARD));
    User director = userRepository.save(TestData.user(
        "plant_director", production, boardMember, Role.DEPARTMENT_MANAGER));
    User directorDeputy = userRepository.save(TestData.user(
        "director_deputy", production, director, Role.DEPARTMENT_MANAGER));
    User manager = userRepository.save(TestData.user(
        "prod_manager", production, director, Role.DEPARTMENT_MANAGER));
    User managerDeputy = userRepository.save(TestData.user(
        "prod_deputy", production, manager, Role.EMPLOYEE));
    User worker = userRepository.save(TestData.user(
        "prod_worker", production, manager, Role.EMPLOYEE));

    deputyAssignmentRepository.save(new DeputyAssignment(
        manager, managerDeputy, 1, TestData.DEFAULT_INSTANT));
    deputyAssignmentRepository.save(new DeputyAssignment(
        director, directorDeputy, 1, TestData.DEFAULT_INSTANT));

    absenceRepository.save(new Absence(
        manager, AbsenceType.SICK_LEAVE, DAY.minusDays(1), DAY.plusDays(3), TestData.DEFAULT_INSTANT));
    absenceRepository.save(new Absence(
        managerDeputy, AbsenceType.VACATION, DAY.minusDays(1), DAY.plusDays(3), TestData.DEFAULT_INSTANT));
    absenceRepository.save(new Absence(
        director, AbsenceType.SICK_LEAVE, DAY.minusDays(1), DAY.plusDays(3), TestData.DEFAULT_INSTANT));

    Resolution escalatedToBoard = approverResolver.resolve(
        new StepTarget.Person(manager.getId()), worker.getId(), DAY);

    assertThat(escalatedToBoard).isEqualTo(new Resolution.AssignedToPerson(
        boardMember.getId(),
        Resolution.Basis.ESCALATION,
        manager.getId(),
        List.of(
            new Resolution.Skipped(manager.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(managerDeputy.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(director.getId(), Resolution.SkipReason.ABSENT)),
        null));

    absenceRepository.save(new Absence(
        boardMember, AbsenceType.VACATION, DAY.minusDays(1), DAY.plusDays(2), TestData.DEFAULT_INSTANT));

    Resolution stoppedBeforeCeo = approverResolver.resolve(
        new StepTarget.Person(manager.getId()), worker.getId(), DAY);

    assertThat(stoppedBeforeCeo).isEqualTo(new Resolution.AssignedToPerson(
        manager.getId(),
        Resolution.Basis.NO_ONE_AVAILABLE,
        null,
        List.of(
            new Resolution.Skipped(manager.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(managerDeputy.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(director.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(boardMember.getId(), Resolution.SkipReason.ABSENT)),
        DAY.plusDays(4)));
  }

  @Test
  void shouldResolveHrRoleQueueWithInactiveAndAbsentMembers() {
    Department hrDept = departmentRepository.save(TestData.department("Kadry"));
    Department production = departmentRepository.save(TestData.department("Produkcja"));

    User hrManager = userRepository.save(TestData.user(
        "hr_manager", hrDept, null, Set.of(Role.DEPARTMENT_MANAGER, Role.HR, Role.EMPLOYEE)));
    User hrSpecialist = TestData.user(
        "hr_specialist", hrDept, hrManager, Set.of(Role.HR, Role.EMPLOYEE));
    hrSpecialist.deactivate();
    hrSpecialist = userRepository.save(hrSpecialist);
    User hrPayroll = userRepository.save(TestData.user(
        "hr_payroll", hrDept, hrManager, Set.of(Role.HR, Role.EMPLOYEE)));
    User worker = userRepository.save(TestData.user(
        "prod_worker", production, null, Role.EMPLOYEE));

    absenceRepository.save(new Absence(
        hrPayroll, AbsenceType.SICK_LEAVE, DAY.minusDays(1), DAY.plusDays(2), TestData.DEFAULT_INSTANT));

    Resolution partialQueue = approverResolver.resolve(
        new StepTarget.RoleQueue(Role.HR), worker.getId(), DAY);

    assertThat(partialQueue).isEqualTo(new Resolution.QueuedForRole(
        Role.HR,
        List.of(hrManager.getId()),
        List.of(
            new Resolution.Skipped(hrSpecialist.getId(), Resolution.SkipReason.INACTIVE),
            new Resolution.Skipped(hrPayroll.getId(), Resolution.SkipReason.ABSENT)),
        null));

    absenceRepository.save(new Absence(
        hrManager, AbsenceType.VACATION, DAY, DAY.plusDays(5), TestData.DEFAULT_INSTANT));

    Resolution emptyQueue = approverResolver.resolve(
        new StepTarget.RoleQueue(Role.HR), worker.getId(), DAY);

    assertThat(emptyQueue).isEqualTo(new Resolution.QueuedForRole(
        Role.HR,
        List.of(),
        List.of(
            new Resolution.Skipped(hrManager.getId(), Resolution.SkipReason.ABSENT),
            new Resolution.Skipped(hrSpecialist.getId(), Resolution.SkipReason.INACTIVE),
            new Resolution.Skipped(hrPayroll.getId(), Resolution.SkipReason.ABSENT)),
        DAY.plusDays(3)));
  }
}

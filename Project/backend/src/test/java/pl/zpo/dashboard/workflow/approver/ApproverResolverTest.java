package pl.zpo.dashboard.workflow.approver;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.workflow.approver.Resolution.AssignedToPerson;
import pl.zpo.dashboard.workflow.approver.Resolution.Basis;
import pl.zpo.dashboard.workflow.approver.Resolution.SkipReason;
import pl.zpo.dashboard.workflow.approver.Resolution.Skipped;
import pl.zpo.dashboard.workflow.approver.Resolution.QueuedForRole;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Testy jednostkowe {@link ApproverResolver}: czysta Java, bez Springa i bez bazy.
 * Hierarchia domyślna: WORKER -> MANAGER -> PLANT_DIRECTOR -> BOARD_OPS -> CEO.
 * Zastępcy MANAGER: DEPUTY_1 (priorytet 1), DEPUTY_2 (priorytet 2).
 */
class ApproverResolverTest {

  private static final LocalDate DAY = LocalDate.of(2026, 3, 10);

  private static final long CEO = 1;
  private static final long BOARD_OPS = 2;
  private static final long HR_MANAGER = 3;
  private static final long HR_SPECIALIST = 4;
  private static final long HR_PAYROLL = 5;
  private static final long PLANT_DIRECTOR = 6;
  private static final long MANAGER = 7;
  private static final long DEPUTY_1 = 8;
  private static final long DEPUTY_2 = 9;
  private static final long WORKER = 10;
  private static final long DIRECTOR_DEPUTY = 11;

  private InMemoryOrgDirectory org;
  private InMemoryAvailabilityCalendar calendar;
  private ApproverResolver resolver;

  @BeforeEach
  void setUpStandardCompany() {
    org = new InMemoryOrgDirectory()
        .addPerson(CEO, null, Role.CEO, Role.BOARD)
        .addPerson(BOARD_OPS, CEO, Role.BOARD)
        .addPerson(HR_MANAGER, BOARD_OPS, Role.DEPARTMENT_MANAGER, Role.HR)
        .addPerson(HR_SPECIALIST, HR_MANAGER, Role.HR)
        .addPerson(HR_PAYROLL, HR_MANAGER, Role.HR)
        .addPerson(PLANT_DIRECTOR, BOARD_OPS, Role.DEPARTMENT_MANAGER)
        .addPerson(MANAGER, PLANT_DIRECTOR, Role.DEPARTMENT_MANAGER)
        .addPerson(DEPUTY_1, MANAGER)
        .addPerson(DEPUTY_2, MANAGER)
        .addPerson(WORKER, MANAGER)
        .addPerson(DIRECTOR_DEPUTY, PLANT_DIRECTOR, Role.DEPARTMENT_MANAGER)
        .addDeputy(MANAGER, DEPUTY_1, 1)
        .addDeputy(MANAGER, DEPUTY_2, 2)
        .addDeputy(PLANT_DIRECTOR, DIRECTOR_DEPUTY, 1);

    calendar = new InMemoryAvailabilityCalendar();
    resolver = new ApproverResolver(org, calendar);
  }

  // --- Cel kroku i zastępcy (RB-01, D-09) ---

  @Test
  void shouldAssignTargetWhenAvailable() {
    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(
        new AssignedToPerson(MANAGER, Basis.TARGET, null, List.of(), null));
  }

  @Test
  void shouldAssignFirstPriorityDeputyWhenTargetIsAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_1, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.ABSENT)), null));
  }

  @Test
  void shouldAssignSecondPriorityDeputyWhenTargetAndFirstDeputyAreAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_2, Basis.DEPUTY, MANAGER,
        List.of(
            new Skipped(MANAGER, SkipReason.ABSENT),
            new Skipped(DEPUTY_1, SkipReason.ABSENT)),
        null));
  }

  @Test
  void shouldTreatTargetAsAbsentWhenAbsenceEndsOnTargetDay() {
    calendar.addAbsence(MANAGER, DAY.minusDays(3), DAY);

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_1, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.ABSENT)), null));
  }

  @Test
  void shouldTreatTargetAsAvailableWhenAbsenceEndedBeforeTargetDay() {
    calendar.addAbsence(MANAGER, DAY.minusDays(3), DAY.minusDays(1));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(
        new AssignedToPerson(MANAGER, Basis.TARGET, null, List.of(), null));
  }

  @Test
  void shouldTreatTargetAsAvailableWhenAbsenceStartsAfterTargetDay() {
    calendar.addAbsence(MANAGER, DAY.plusDays(1), DAY.plusDays(5));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(
        new AssignedToPerson(MANAGER, Basis.TARGET, null, List.of(), null));
  }

  @Test
  void shouldAssignDeputyWhenTargetIsInactive() {
    org.deactivate(MANAGER);

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_1, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.INACTIVE)), null));
  }

  @Test
  void shouldSelectDeputyByPriorityRegardlessOfRegistrationOrder() {
    org.clearDeputies(MANAGER)
        .addDeputy(MANAGER, DEPUTY_1, 2)
        .addDeputy(MANAGER, DEPUTY_2, 1);
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_2, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.ABSENT)), null));
  }

  @Test
  void shouldThrowIllegalStateWhenTargetDoesNotExist() {
    assertThatThrownBy(() -> resolver.resolve(new StepTarget.Person(999), WORKER, DAY))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("999");
  }

  // --- Eskalacja w górę hierarchii (D-02, D-12) ---

  @Test
  void shouldEscalateToSupervisorWhenTargetAndDeputiesAreAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);
    assertThat(actual).isEqualTo(new AssignedToPerson(PLANT_DIRECTOR, Basis.ESCALATION,
        MANAGER, List.of(new Skipped(MANAGER, SkipReason.ABSENT), new Skipped(DEPUTY_1,
        SkipReason.ABSENT), new Skipped(DEPUTY_2, SkipReason.ABSENT)), null));
  }

  @Test
  void shouldSkipSupervisorDeputiesAndEscalateToBoardWhenSupervisorIsAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(PLANT_DIRECTOR, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);
    assertThat(actual).isEqualTo(new AssignedToPerson(BOARD_OPS, Basis.ESCALATION,
        MANAGER, List.of(
        new Skipped(MANAGER, SkipReason.ABSENT),
        new Skipped(DEPUTY_1, SkipReason.ABSENT),
        new Skipped(DEPUTY_2, SkipReason.ABSENT),
        new Skipped(PLANT_DIRECTOR, SkipReason.ABSENT)),
        null));
  }

  @Test
  void shouldStopEscalationBeforeCeoAndReturnTargetExpectedReturnDateWhenBoardIsAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(PLANT_DIRECTOR, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(BOARD_OPS, DAY.minusDays(2), DAY.plusDays(3));
    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);
    assertThat(actual).isEqualTo(new AssignedToPerson(MANAGER, Basis.NO_ONE_AVAILABLE,
        null, List.of(
        new Skipped(MANAGER, SkipReason.ABSENT),
        new Skipped(DEPUTY_1, SkipReason.ABSENT),
        new Skipped(DEPUTY_2, SkipReason.ABSENT),
        new Skipped(PLANT_DIRECTOR, SkipReason.ABSENT),
        new Skipped(BOARD_OPS, SkipReason.ABSENT)),
        DAY.plusDays(4)));
  }

  @Test
  void shouldRecordSupervisorOnceAndContinueEscalationWhenSupervisorWasAlreadyCheckedAsDeputy() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(PLANT_DIRECTOR, DAY.minusDays(2), DAY.plusDays(3));
    org.addDeputy(MANAGER, PLANT_DIRECTOR, 3);
    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(BOARD_OPS, Basis.ESCALATION,
        MANAGER, List.of(
        new Skipped(MANAGER, SkipReason.ABSENT),
        new Skipped(DEPUTY_1, SkipReason.ABSENT),
        new Skipped(DEPUTY_2, SkipReason.ABSENT),
        new Skipped(PLANT_DIRECTOR, SkipReason.ABSENT)),
        null));
  }

  @Test
  void shouldTerminateWithoutLoopingWhenSupervisorHierarchyContainsCycle() {
    long personA = 101;
    long personB = 102;
    long requester = 103;

    InMemoryOrgDirectory cyclicOrg = new InMemoryOrgDirectory()
        .addPerson(personA, personB, Role.DEPARTMENT_MANAGER)
        .addPerson(personB, personA, Role.DEPARTMENT_MANAGER)
        .addPerson(requester, personA);
    InMemoryAvailabilityCalendar cyclicCalendar = new InMemoryAvailabilityCalendar()
        .addAbsence(personA, DAY.minusDays(1), DAY.plusDays(1))
        .addAbsence(personB, DAY.minusDays(1), DAY.plusDays(1));
    ApproverResolver cyclicResolver = new ApproverResolver(cyclicOrg, cyclicCalendar);

    Resolution actual = assertTimeoutPreemptively(
        Duration.ofSeconds(1),
        () -> cyclicResolver.resolve(new StepTarget.Person(personA), requester, DAY));

    assertThat(actual).isEqualTo(new AssignedToPerson(
        personA, Basis.NO_ONE_AVAILABLE, null,
        List.of(
            new Skipped(personA, SkipReason.ABSENT),
            new Skipped(personB, SkipReason.ABSENT)),
        DAY.plusDays(2)));
  }

  @Test
  void shouldReturnNoOneAvailableWhenAbsentTargetHasNoSupervisor() {
    long loneTarget = 201;
    long requester = 202;

    InMemoryOrgDirectory smallOrg = new InMemoryOrgDirectory()
        .addPerson(loneTarget, null, Role.DEPARTMENT_MANAGER)
        .addPerson(requester, loneTarget);
    InMemoryAvailabilityCalendar smallCalendar = new InMemoryAvailabilityCalendar()
        .addAbsence(loneTarget, DAY.minusDays(1), DAY.plusDays(1));
    ApproverResolver smallResolver = new ApproverResolver(smallOrg, smallCalendar);

    Resolution actual = smallResolver.resolve(new StepTarget.Person(loneTarget),
        requester, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        loneTarget, Basis.NO_ONE_AVAILABLE, null,
        List.of(new Skipped(loneTarget, SkipReason.ABSENT)),
        DAY.plusDays(2)));
  }

  // --- Brak dostępnych osób i data powrotu (D-13) ---

  @Test
  void shouldReturnNullExpectedReturnDateWhenTargetIsInactiveAndNoOneElseIsAvailable() {
    org.deactivate(MANAGER);
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(PLANT_DIRECTOR, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(BOARD_OPS, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), WORKER, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        MANAGER, Basis.NO_ONE_AVAILABLE, null,
        List.of(
            new Skipped(MANAGER, SkipReason.INACTIVE),
            new Skipped(DEPUTY_1, SkipReason.ABSENT),
            new Skipped(DEPUTY_2, SkipReason.ABSENT),
            new Skipped(PLANT_DIRECTOR, SkipReason.ABSENT),
            new Skipped(BOARD_OPS, SkipReason.ABSENT)),
        null));
  }

  // --- Brak samoakceptacji (RB-02, D-14) ---

  @Test
  void shouldSkipDeputyWhenDeputyIsRequester() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), DEPUTY_1, DAY);
    assertThat(actual).isEqualTo(new AssignedToPerson(DEPUTY_2, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.ABSENT), new Skipped(DEPUTY_1,
            SkipReason.REQUESTER)), null));
  }

  @Test
  void shouldSkipTargetAndAssignDeputyWhenTargetIsRequester() {
    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), MANAGER, DAY);
    assertThat(actual).isEqualTo(new AssignedToPerson(DEPUTY_1, Basis.DEPUTY, MANAGER,
        List.of(new Skipped(MANAGER, SkipReason.REQUESTER)), null));
  }

  @Test
  void shouldSkipSupervisorAndContinueEscalationWhenSupervisorIsRequester() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), PLANT_DIRECTOR
        , DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        BOARD_OPS, Basis.ESCALATION, MANAGER,
        List.of(
            new Skipped(MANAGER, SkipReason.ABSENT),
            new Skipped(DEPUTY_1, SkipReason.ABSENT),
            new Skipped(DEPUTY_2, SkipReason.ABSENT),
            new Skipped(PLANT_DIRECTOR, SkipReason.REQUESTER)),
        null));
  }

  @Test
  void shouldThrowNoEligibleApproverWhenTargetIsRequesterAndNoOneElseIsAvailable() {
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_2, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(PLANT_DIRECTOR, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(BOARD_OPS, DAY.minusDays(2), DAY.plusDays(3));

    assertThatThrownBy(() -> resolver.resolve(new StepTarget.Person(MANAGER), MANAGER,
        DAY))
        .isInstanceOf(NoEligibleApproverException.class);
  }

  @Test
  void shouldRecordRequesterReasonOverAbsentWhenRequesterIsAlsoAbsent() {
    calendar.addAbsence(MANAGER, DAY.minusDays(2), DAY.plusDays(3));
    calendar.addAbsence(DEPUTY_1, DAY.minusDays(2), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.Person(MANAGER), DEPUTY_1, DAY);

    assertThat(actual).isEqualTo(new AssignedToPerson(
        DEPUTY_2, Basis.DEPUTY, MANAGER,
        List.of(
            new Skipped(MANAGER, SkipReason.ABSENT),
            new Skipped(DEPUTY_1, SkipReason.REQUESTER)),
        null));
  }

  // --- Kolejki grupowe roli (D4, D-03) ---

  @Test
  void shouldIncludeAllRoleMembersSortedByIdWhenAllAreAvailable() {
    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.HR), WORKER, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.HR,
        List.of(HR_MANAGER, HR_SPECIALIST, HR_PAYROLL), List.of(), null));
  }

  @Test
  void shouldExcludeRequesterFromRoleQueueAndRecordRequesterReason() {
    // D4-2: Role.HR, wnioskodawca HR_SPECIALIST -> [HR_MANAGER, HR_PAYROLL], skipped =
    // [HR_SPECIALIST REQUESTER]

    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.HR),
        HR_SPECIALIST, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.HR,
        List.of(HR_MANAGER, HR_PAYROLL), List.of(new Skipped(HR_SPECIALIST,
        SkipReason.REQUESTER)), null));
  }

  @Test
  void shouldExcludeInactiveAndAbsentMembersFromRoleQueue() {
    // D4-3: Role.HR, HR_SPECIALIST nieaktywny, HR_PAYROLL nieobecny -> [HR_MANAGER],
    // skipped = [INACTIVE, ABSENT]
    calendar.addAbsence(HR_SPECIALIST, DAY.minusDays(1), DAY.plusDays(1));
    org.deactivate(HR_PAYROLL);
    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.HR),
        WORKER, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.HR,
        List.of(HR_MANAGER), List.of(
        new Skipped(HR_SPECIALIST, SkipReason.ABSENT),
        new Skipped(HR_PAYROLL, SkipReason.INACTIVE)
    ), null));
  }

  @Test
  void shouldReturnEarliestExpectedReturnDateWhenAllRoleMembersAreAbsent() {
    calendar.addAbsence(HR_MANAGER, DAY.minusDays(1), DAY.plusDays(1));
    calendar.addAbsence(HR_PAYROLL, DAY.minusDays(1), DAY.plusDays(2));
    calendar.addAbsence(HR_SPECIALIST, DAY.minusDays(1), DAY.plusDays(3));

    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.HR),
        WORKER, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.HR,
        List.of(), List.of(
        new Skipped(HR_MANAGER, SkipReason.ABSENT),
        new Skipped(HR_SPECIALIST, SkipReason.ABSENT),
        new Skipped(HR_PAYROLL, SkipReason.ABSENT)
    ), DAY.plusDays(2)));
  }

  @Test
  void shouldReturnNullExpectedReturnDateWhenOnlyActiveRoleMemberIsRequester() {
    // D4-5: Role.HR, pozostali nieaktywni, jedyny aktywny to wnioskodawca -> [],
    // expectedReturnDate = null
    org.deactivate(HR_SPECIALIST);
    org.deactivate(HR_PAYROLL);

    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.HR),
        HR_MANAGER, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.HR,
        List.of(), List.of(
        new Skipped(HR_MANAGER, SkipReason.REQUESTER),
        new Skipped(HR_SPECIALIST, SkipReason.INACTIVE),
        new Skipped(HR_PAYROLL, SkipReason.INACTIVE)
    ), null));
  }

  @Test
  void shouldReturnEmptyRoleQueueAndNullReturnDateWhenRoleHasNoMembers() {
    // D4-6: Role.ADMIN (brak członków) -> [], skipped = [], expectedReturnDate = null
    Resolution actual = resolver.resolve(new StepTarget.RoleQueue(Role.ADMIN),
        WORKER, DAY);

    assertThat(actual).isEqualTo(new QueuedForRole(Role.ADMIN,
        List.of(), List.of(), null));

  }
}

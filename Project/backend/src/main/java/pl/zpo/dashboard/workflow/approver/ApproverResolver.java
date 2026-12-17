package pl.zpo.dashboard.workflow.approver;

import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.workflow.approver.Resolution.AssignedToPerson;
import pl.zpo.dashboard.workflow.approver.Resolution.Basis;
import pl.zpo.dashboard.workflow.approver.Resolution.SkipReason;
import pl.zpo.dashboard.workflow.approver.Resolution.Skipped;

import java.time.LocalDate;
import java.util.*;

/**
 * Serwis domenowy wyznaczający akceptującego kroku (RB-01, RB-02, D-02, D-03, D-09,
 * D-12..D-14).
 * Czysta Java bez Springa i JPA; klasa jest bezstanowa (bezpieczna jako singleton
 * Springa).
 */
public final class ApproverResolver {

  private final OrgDirectory orgDirectory;
  private final AvailabilityCalendar availabilityCalendar;

  public ApproverResolver(OrgDirectory orgDirectory,
                          AvailabilityCalendar availabilityCalendar) {
    this.orgDirectory = Objects.requireNonNull(orgDirectory,
        "Port OrgDirectory jest " + "wymagany.");
    this.availabilityCalendar = Objects.requireNonNull(availabilityCalendar, "Port " +
        "AvailabilityCalendar jest wymagany.");
  }

  public Resolution resolve(StepTarget target, long requesterId, LocalDate day) {
    Objects.requireNonNull(target, "Cel kroku jest wymagany.");
    Objects.requireNonNull(day, "Dzień wyznaczenia akceptującego jest wymagany.");

    return switch (target) {
      case StepTarget.Person person -> resolvePerson(person.userId(), requesterId, day);
      case StepTarget.RoleQueue queue -> resolveRoleQueue(queue.role(), requesterId, day);
    };
  }

  private Resolution resolveRoleQueue(Role role, long requesterId, LocalDate day) {
    List<Skipped> skipped = new ArrayList<>();
    Set<Long> checked = new HashSet<>();
    var members =
        orgDirectory.findMembers(role).stream()
            .sorted(Comparator.comparingLong(OrgPerson::id)).toList();

    List<Long> availableIds = new ArrayList<>();
    for (OrgPerson member : members) {
      if (isAvailable(member, requesterId, day, skipped, checked)) {
        availableIds.add(member.id());
      }
    }

    LocalDate earliestExpectedReturn = availableIds.isEmpty()
        ? members.stream()
            .filter(person -> person.active() && person.id() != requesterId)
            .map(a -> AbsencePeriod.firstAvailableDayFrom(
                availabilityCalendar.findAbsencesEndingOnOrAfter(a.id(), day), day))
            .min(LocalDate::compareTo)
            .orElse(null)
        : null;

    return new Resolution.QueuedForRole(role, availableIds, skipped, earliestExpectedReturn);
  }

  private Resolution resolvePerson(long targetId, long requesterId, LocalDate day) {

    OrgPerson target = requirePerson(targetId);
    List<Skipped> skipped = new ArrayList<>();
    Set<Long> checked = new HashSet<>();


    // 1. Cel kroku
    if (isAvailable(target, requesterId, day, skipped, checked)) {
      return new AssignedToPerson(target.id(), Basis.TARGET, null, skipped, null);
    }

    // 2. Zastępcy celu w kolejności priorytetu (D-09)
    List<OrgDirectory.Deputy> deputies =
        orgDirectory.findDeputies(target.id()).stream().sorted(Comparator.comparingInt(OrgDirectory.Deputy::priority)).toList();

    for (OrgDirectory.Deputy deputyRef : deputies) {
      OrgPerson deputy = requirePerson(deputyRef.deputyId());
      if (isAvailable(deputy, requesterId, day, skipped, checked)) {
        return new AssignedToPerson(deputy.id(), Basis.DEPUTY, target.id(), skipped,
            null);
      }
    }

    Long nextId = target.supervisorId();
    Set<Long> visitedSupervisors = new HashSet<>();
    visitedSupervisors.add(target.id());
    while (nextId != null && visitedSupervisors.add(nextId)) {

      OrgPerson supervisor = requirePerson(nextId);

      if (supervisor.hasRole(Role.CEO)) break;
      if (isAvailable(supervisor, requesterId, day, skipped, checked)) {
        return new AssignedToPerson(supervisor.id(), Basis.ESCALATION, target.id(),
            skipped, null);
      }
      if (supervisor.hasRole(Role.BOARD)) break;
      nextId = supervisor.supervisorId();
    }

    if (targetId == requesterId)
      throw new NoEligibleApproverException("Wnioskodawca nie może zaakceptować " + "w" +
          "łasnego wniosku.");

    var returnDate = target.active() ?
        AbsencePeriod.firstAvailableDayFrom(availabilityCalendar
                .findAbsencesEndingOnOrAfter(target.id(), day),
        day) : null;

    return new AssignedToPerson(target.id(), Basis.NO_ONE_AVAILABLE, null, skipped,
        returnDate);
  }

  private boolean isAvailable(OrgPerson candidate, long requesterId, LocalDate day,
                              List<Skipped> skipped, Set<Long> checked) {
    if (!checked.add(candidate.id())) {
      return false;
    }
    if (candidate.id() == requesterId) {
      skipped.add(new Skipped(candidate.id(), SkipReason.REQUESTER));
      return false;
    }
    if (!candidate.active()) {
      skipped.add(new Skipped(candidate.id(), SkipReason.INACTIVE));
      return false;
    }
    if (isAbsentOn(candidate.id(), day)) {
      skipped.add(new Skipped(candidate.id(), SkipReason.ABSENT));
      return false;
    }
    return true;
  }

  private boolean isAbsentOn(long userId, LocalDate day) {
    return availabilityCalendar.findAbsencesEndingOnOrAfter(userId, day).stream().anyMatch(period -> period.covers(day));
  }

  private OrgPerson requirePerson(long userId) {
    return orgDirectory.findPerson(userId).orElseThrow(() -> new IllegalStateException(
        "Brak osoby o id " + userId + " w strukturze " + "organizacyjnej."));
  }
}

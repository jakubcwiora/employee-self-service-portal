package pl.zpo.dashboard.workflow;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.templates.FieldDefinition;
import pl.zpo.dashboard.templates.RequestTemplate;
import pl.zpo.dashboard.templates.RequestTemplateKind;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Korzeń agregatu wniosku (RB-03..RB-06, D-05..D-08).
 */
@Entity
@Table(name = "requests")
public class Request extends BaseEntity {

  private static final int MAX_TEMPLATE_NAME_LENGTH = 255;
  private static final int MAX_KIND_LENGTH = 50;
  private static final int MAX_STATUS_LENGTH = 50;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "template_id", nullable = false)
  private RequestTemplate template;

  @Column(name = "template_name_snapshot", nullable = false, length =
      MAX_TEMPLATE_NAME_LENGTH)
  private String templateNameSnapshot;

  @Enumerated(EnumType.STRING)
  @Column(name = "template_kind_snapshot", nullable = false, length = MAX_KIND_LENGTH)
  private RequestTemplateKind templateKindSnapshot;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "fields_definition_snapshot", nullable = false, columnDefinition =
      "jsonb")
  private List<FieldDefinition> fieldsDefinitionSnapshot = new ArrayList<>();

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "field_values", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> fieldValues = new LinkedHashMap<>();

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "requester_id", nullable = false)
  private User requester;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = MAX_STATUS_LENGTH)
  private RequestStatus status;

  @Column(name = "leave_start")
  private @Nullable LocalDate leaveStart;

  @Column(name = "leave_end")
  private @Nullable LocalDate leaveEnd;

  @Version
  @Column(name = "version", nullable = false)
  private @Nullable Long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("occurredAt ASC, id ASC")
  private List<RequestHistoryEntry> historyEntries = new ArrayList<>();

  @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("position ASC")
  private List<RequestStep> steps = new ArrayList<>();

  // Wymagany przez JPA/Hibernate.
  protected Request() {
  }

  public Request(RequestTemplate template, User requester,
                 Map<String, Object> fieldValues, @Nullable LocalDate leaveStart,
                 @Nullable LocalDate leaveEnd, Instant createdAt) {
    applyTemplateSnapshot(template);
    applyRequester(requester);
    applyFieldValues(fieldValues);
    applyLeavePeriod(leaveStart, leaveEnd);
    this.status = RequestStatus.SUBMITTED;
    this.createdAt = Objects.requireNonNull(createdAt, "Data złożenia wniosku jest " +
        "wymagana.");
    this.updatedAt = this.createdAt;
  }

  // --- Publiczne metody agregatu (szkielety do implementacji) ---

  public void approveCurrentStep(User actor, @Nullable String comment, Instant now) {
    if (status.isTerminal())
      throw new IllegalStateException("Wniosek jest już zakończony.");
    Objects.requireNonNull(actor, "Wykonawca jest wymagany.");
    Objects.requireNonNull(now, "Czas wykonania decyzji jest wymagany.");

    RequestStep currentStep = getCurrentStep();
    int currentIndex = steps.indexOf(currentStep);
    currentStep.applyDecidedBy(actor);
    currentStep.applyStatus(StepStatus.APPROVED);
    currentStep.applyDecisionComment(comment);
    currentStep.applyDecidedAt(now);

    recordHistory(HistoryEventType.APPROVED, actor, comment, now);
    boolean hasNextStep = currentIndex + 1 < steps.size();
    if (hasNextStep) {
      if (status == RequestStatus.SUBMITTED) {
        transitionTo(RequestStatus.IN_APPROVAL, now);
      } else this.updatedAt = now;
    } else {
      transitionTo(RequestStatus.APPROVED, now);
    }
  }

  public void rejectCurrentStep(User actor, @Nullable String comment, Instant now) {
    if (status.isTerminal())
      throw new IllegalStateException("Wniosek jest już zakończony.");
    Objects.requireNonNull(actor, "Wykonawca jest wymagany.");
    Objects.requireNonNull(now, "Czas wykonania decyzji jest wymagany.");

    RequestStep currentStep = getCurrentStep();
    currentStep.applyDecidedBy(actor);
    currentStep.applyStatus(StepStatus.REJECTED);
    cancelRemainingSteps();
    currentStep.applyDecisionComment(comment);
    currentStep.applyDecidedAt(now);

    recordHistory(HistoryEventType.REJECTED, actor, comment, now);
    transitionTo(RequestStatus.REJECTED,now);
  }

  public void forwardCurrentStep(User actor, User targetUser, @Nullable String comment,
                                 Instant now) {
    if (status.isTerminal()) {
      throw new IllegalStateException("Wniosek jest już zakończony.");
    }
    Objects.requireNonNull(actor, "Wykonawca jest wymagany.");
    Objects.requireNonNull(targetUser, "Osoba docelowa przekazania jest wymagana.");
    Objects.requireNonNull(now, "Czas wykonania decyzji jest wymagany.");

    RequestStep currentStep = getCurrentStep();
    int currentIndex = steps.indexOf(currentStep);
    int currentPosition = currentStep.getPosition();

    currentStep.applyDecidedBy(actor);
    currentStep.applyStatus(StepStatus.FORWARDED);
    currentStep.applyDecisionComment(comment);
    currentStep.applyDecidedAt(now);

    shiftStepPositionsAfter(currentPosition);
    RequestStep forwardedStep = RequestStep.forPerson(this, currentPosition + 1, targetUser);
    steps.add(currentIndex + 1, forwardedStep);

    recordHistory(HistoryEventType.FORWARDED, actor, comment, now);
    if (status == RequestStatus.SUBMITTED) {
      transitionTo(RequestStatus.IN_APPROVAL, now);
    } else {
      this.updatedAt = now;
    }
  }

  public void withdraw(User actor, @Nullable String comment, Instant now) {
    Objects.requireNonNull(actor, "Wykonawca jest wymagany.");
    Objects.requireNonNull(now, "Czas wycofania wniosku jest wymagany.");

    if (status != RequestStatus.SUBMITTED && status != RequestStatus.IN_APPROVAL) {
      throw new IllegalStateTransitionException(status, RequestStatus.WITHDRAWN);
    }
    if (!requester.equals(actor)) {
      throw new IllegalArgumentException("Wniosek może wycofać wyłącznie wnioskodawca.");
    }

    cancelRemainingSteps();
    recordHistory(HistoryEventType.WITHDRAWN, actor, comment, now);
    transitionTo(RequestStatus.WITHDRAWN, now);
  }

  public void activateNextStepForPerson(
      User effectiveApprover,
      @Nullable User delegatedForUser,
      @Nullable String unavailableWarning
  ) {
    Objects.requireNonNull(effectiveApprover, "Wyznaczony akceptujący jest wymagany.");
    RequestStep nextStep = requireNextPendingStep();
    if (nextStep.getAssigneeType() != AssigneeType.PERSON) {
      throw new IllegalStateException("Następny krok oczekuje przypisania do roli, nie do osoby.");
    }
    nextStep.applyEffectiveApprover(effectiveApprover);
    nextStep.applyDelegatedForUser(delegatedForUser);
    nextStep.applyUnavailableWarning(unavailableWarning);
    nextStep.applyStatus(StepStatus.ACTIVE);
  }

  public void activateNextStepForRole(@Nullable String unavailableWarning) {
    RequestStep nextStep = requireNextPendingStep();
    if (nextStep.getAssigneeType() != AssigneeType.ROLE) {
      throw new IllegalStateException("Następny krok oczekuje przypisania do osoby, nie do roli.");
    }
    nextStep.applyUnavailableWarning(unavailableWarning);
    nextStep.applyStatus(StepStatus.ACTIVE);
  }

  void addStepForPerson(User targetUser) {
    steps.add(RequestStep.forPerson(this, steps.size() + 1, targetUser));
  }

  void addStepForRole(Role targetRole) {
    steps.add(RequestStep.forRole(this, steps.size() + 1, targetRole));
  }

  public Optional<RequestStep> findNextPendingStep() {
    return steps.stream()
        .filter(step -> step.getStatus() == StepStatus.PENDING)
        .findFirst();
  }

  // --- Gettery ---

  public RequestTemplate getTemplate() {
    return template;
  }

  public String getTemplateNameSnapshot() {
    return templateNameSnapshot;
  }

  public RequestTemplateKind getTemplateKindSnapshot() {
    return templateKindSnapshot;
  }

  public List<FieldDefinition> getFieldsDefinitionSnapshot() {
    return Collections.unmodifiableList(fieldsDefinitionSnapshot);
  }

  public Map<String, Object> getFieldValues() {
    return Collections.unmodifiableMap(fieldValues);
  }

  public User getRequester() {
    return requester;
  }

  public RequestStatus getStatus() {
    return status;
  }

  public @Nullable LocalDate getLeaveStart() {
    return leaveStart;
  }

  public @Nullable LocalDate getLeaveEnd() {
    return leaveEnd;
  }

  public @Nullable Long getVersion() {
    return version;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public List<RequestHistoryEntry> getHistoryEntries() {
    return Collections.unmodifiableList(historyEntries);
  }

  public List<RequestStep> getSteps() {
    return Collections.unmodifiableList(steps);
  }

  public RequestStep getCurrentStep() {
    return steps.stream()
        .filter(r -> r.getStatus() == StepStatus.ACTIVE)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Brak aktywnego kroku we wniosku."));
  }

  // --- Proste metody walidacji / przypisania (busywork) ---

  private void applyTemplateSnapshot(RequestTemplate template) {
    Objects.requireNonNull(template, "Szablon wniosku jest wymagany.");
    this.template = template;
    this.templateNameSnapshot = template.getName();
    this.templateKindSnapshot = template.getKind();
    this.fieldsDefinitionSnapshot = new ArrayList<>(template.getFieldDefinitions());
  }

  private void applyRequester(User requester) {
    this.requester = Objects.requireNonNull(requester, "Wnioskodawca jest wymagany.");
  }

  private void applyFieldValues(Map<String, Object> fieldValues) {
    Objects.requireNonNull(fieldValues, "Wartości pól wniosku są wymagane.");
    this.fieldValues = new LinkedHashMap<>(fieldValues);
  }

  private void applyLeavePeriod(@Nullable LocalDate leaveStart,
                                @Nullable LocalDate leaveEnd) {
    if (this.templateKindSnapshot == RequestTemplateKind.LEAVE) {
      if (leaveStart == null || leaveEnd == null) {
        throw new IllegalArgumentException("Wniosek urlopowy wymaga podania daty " +
            "początku i końca urlopu.");
      }
      if (leaveEnd.isBefore(leaveStart)) {
        throw new IllegalArgumentException("Data końca urlopu nie może być wcześniejsza" +
            " niż data początku.");
      }
      this.leaveStart = leaveStart;
      this.leaveEnd = leaveEnd;
      return;
    }

    if (leaveStart != null || leaveEnd != null) {
      throw new IllegalArgumentException("Tylko wniosek urlopowy może posiadać okres " +
          "urlopu.");
    }
    this.leaveStart = null;
    this.leaveEnd = null;
  }

  // --- Bardziej złożone metody prywatne (szkielety do implementacji) ---

  private void transitionTo(RequestStatus target, Instant now) {
    this.status = status.transitionTo(target);
    this.updatedAt = now;
  }

  private void cancelRemainingSteps() {
    for (RequestStep step : steps) {
      if (step.getStatus() == StepStatus.ACTIVE || step.getStatus() == StepStatus.PENDING) {
        step.applyStatus(StepStatus.CANCELLED);
      }
    }
  }

  private void shiftStepPositionsAfter(int position) {
    for (int i = steps.size() - 1; i >= 0; i--) {
      RequestStep step = steps.get(i);
      if (step.getPosition() > position) {
        step.applyPosition(step.getPosition() + 1);
      }
    }
  }

  private RequestStep requireNextPendingStep() {
    if (status.isTerminal()) {
      throw new IllegalStateException("Nie można aktywować kroku dla zakończonego wniosku.");
    }
    boolean hasActive = steps.stream().anyMatch(step -> step.getStatus() == StepStatus.ACTIVE);
    if (hasActive) {
      throw new IllegalStateException("Wniosek ma już aktywny krok.");
    }
    return findNextPendingStep()
        .orElseThrow(() -> new IllegalStateException("Brak oczekującego kroku do aktywacji."));
  }

  void recordHistory(HistoryEventType eventType, @Nullable User actor,
                     @Nullable String comment, Instant now) {
    this.historyEntries.add(new RequestHistoryEntry(this, eventType, actor, comment,
        now));
  }
}

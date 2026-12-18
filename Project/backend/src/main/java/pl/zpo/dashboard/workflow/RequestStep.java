package pl.zpo.dashboard.workflow;

import jakarta.persistence.*;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "request_steps")
public class RequestStep extends BaseEntity {

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "request_id", nullable = false, updatable = false)
  private Request request;

  @Column(name = "position", nullable = false)
  private int position;

  @Enumerated(EnumType.STRING)
  @Column(name = "assignee_type", nullable = false)
  private AssigneeType assigneeType;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "target_user_id", updatable = false)
  private @Nullable User targetUser;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_role", updatable = false)
  private @Nullable Role targetRole;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "effective_approver_id")
  private @Nullable User effectiveApprover;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "delegated_for_user_id")
  private @Nullable User delegatedForUser;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false)
  private StepStatus status;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "decided_by_id")
  private @Nullable User decidedBy;

  @Column(name = "decision_comment")
  private @Nullable String decisionComment;

  @Column(name = "decided_at")
  private @Nullable Instant decidedAt;

  @Column(name = "unavailable_warning")
  private @Nullable String unavailableWarning;

  protected RequestStep() {
  }

  private RequestStep(Request request, int position, AssigneeType assigneeType,
                      @Nullable User targetUser, @Nullable Role targetRole,
                      @Nullable User effectiveApprover, @Nullable User delegatedForUser,
                      StepStatus status, @Nullable User decidedBy,
                      @Nullable String decisionComment, @Nullable Instant decidedAt,
                      @Nullable String unavailableWarning) {
    applyRequest(request);
    applyPosition(position);
    applyAssigneeType(assigneeType);
    applyTargetUserId(targetUser);
    applyTargetRole(targetRole);
    applyEffectiveApprover(effectiveApprover);
    applyDelegatedForUser(delegatedForUser);
    applyStatus(status);
    applyDecidedBy(decidedBy);
    applyDecisionComment(decisionComment);
    applyDecidedAt(decidedAt);
    applyUnavailableWarning(unavailableWarning);
  }

  static RequestStep forPerson(Request request, int position, User targetUser) {
    Objects.requireNonNull(targetUser, "Docelowy akceptujący kroku PERSON jest wymagany.");
    return new RequestStep(
        request, position, AssigneeType.PERSON,
        targetUser, null,
        null, null,
        StepStatus.PENDING, null, null, null, null
    );
  }

  static RequestStep forRole(Request request, int position, Role targetRole) {
    Objects.requireNonNull(targetRole, "Docelowa rola kroku ROLE jest wymagana.");
    return new RequestStep(
        request, position, AssigneeType.ROLE,
        null, targetRole,
        null, null,
        StepStatus.PENDING, null, null, null, null
    );
  }

  void applyRequest(Request request) {
    this.request = Objects.requireNonNull(request, "Pole 'request' jest wymagane.");
  }

  void applyPosition(int position) {
    if (position < 1) {
      throw new IllegalArgumentException("Pozycja kroku musi być większa lub równa 1.");
    }
    this.position = position;
  }

  void applyAssigneeType(AssigneeType assigneeType) {
    this.assigneeType = Objects.requireNonNull(assigneeType, "Pole 'assigneeType' jest " +
        "wymagane.");
  }

  void applyTargetUserId(@Nullable User targetUserId) {
    this.targetUser = targetUserId;
  }

  void applyTargetRole(@Nullable Role targetRole) {
    this.targetRole = targetRole;
  }

  void applyEffectiveApprover(@Nullable User effectiveApprover) {
    this.effectiveApprover = effectiveApprover;
  }

  void applyDelegatedForUser(@Nullable User delegatedForUser) {
    this.delegatedForUser = delegatedForUser;
  }

  void applyStatus(StepStatus status) {
    this.status = Objects.requireNonNull(status, "Pole 'status' jest wymagane.");
  }

  void applyDecidedBy(@Nullable User decidedBy) {
    this.decidedBy = decidedBy;
  }

  void applyDecisionComment(@Nullable String decisionComment) {
    this.decisionComment = normalizeOptionalText(decisionComment);
  }

  void applyDecidedAt(@Nullable Instant decidedAt) {
    this.decidedAt = decidedAt;
  }

  void applyUnavailableWarning(@Nullable String unavailableWarning) {
    this.unavailableWarning = normalizeOptionalText(unavailableWarning);
  }

  private static @Nullable String normalizeOptionalText(@Nullable String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  // -- Gettery -- //
  public Request getRequest() {
    return request;
  }

  public int getPosition() {
    return position;
  }

  public AssigneeType getAssigneeType() {
    return assigneeType;
  }

  public @Nullable User getTargetUser() {
    return targetUser;
  }

  public @Nullable Role getTargetRole() {
    return targetRole;
  }

  public @Nullable User getEffectiveApprover() {
    return effectiveApprover;
  }

  public @Nullable User getDelegatedForUser() {
    return delegatedForUser;
  }

  public StepStatus getStatus() {
    return status;
  }

  public @Nullable User getDecidedBy() {
    return decidedBy;
  }

  public @Nullable String getDecisionComment() {
    return decisionComment;
  }

  public @Nullable Instant getDecidedAt() {
    return decidedAt;
  }

  public @Nullable String getUnavailableWarning() {
    return unavailableWarning;
  }
}

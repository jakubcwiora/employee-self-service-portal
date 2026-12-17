package pl.zpo.dashboard.availability;

import jakarta.persistence.*;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.User;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "deputy_assignments")
public class DeputyAssignment extends BaseEntity {

  @Column(name = "priority", nullable = false)
  private int priority;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "principal_id", nullable = false)
  private User principal;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "deputy_id", nullable = false)
  private User deputy;

  @Column(name = "assigned_at", nullable = false)
  private Instant assignedAt;

  protected DeputyAssignment() {
  }

  public DeputyAssignment(User principal, User deputy, int priority, Instant assignedAt) {
    applyPriority(priority);
    applyDeputy(principal, deputy);
    this.assignedAt = Objects.requireNonNull(assignedAt,
        "Data utworzenia zastępstwa jest wymagana.");
  }
  // --- Prywatne metody pomocnicze ---

  private void applyPriority(int priority) {
    if (priority <= 0)
      throw new IllegalArgumentException("Priorytet musi być większy od zera.");
    this.priority = priority;
  }

  private void applyDeputy(User principal, User deputy) {
    Objects.requireNonNull(principal, "Zastępowany nie może być pusty.");
    Objects.requireNonNull(deputy, "Zastępujący nie może być pusty.");

    if (principal.equals(deputy))
      throw new IllegalArgumentException("Użytkownik nie może sam się zastępować.");
    this.deputy = deputy;
    this.principal = principal;
  }

  // --- Publiczne metody ---
  public void updatePriority(int priority) {
    applyPriority(priority);
  }

  public void assignDeputy(User deputy, Instant assignedAt) {
    Objects.requireNonNull(assignedAt, "Data utworzenia zastępstwa jest wymagana.");
    applyDeputy(this.principal, deputy);
    this.assignedAt = assignedAt;
  }

  public int getPriority() {
    return priority;
  }

  public User getPrincipal() {
    return principal;
  }

  public User getDeputy() {
    return deputy;
  }

  public Instant getAssignedAt() {
    return assignedAt;
  }
}

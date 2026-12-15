package pl.zpo.dashboard.availability;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.User;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "deputy_assignments")
public class DeputyAssignment extends BaseEntity {


  @NotNull
  @Column(name = "priority", nullable = false)
  private int priority;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "principal_id")
  private User principal;


  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "deputy_id")
  private User deputy;

  @Column(name = "assigned_at")
  private Instant assignedAt;


  // --- Prywatne metody pomocnicze ---

  private void applyPriority(int priority) {
    if (priority <= 0)
      throw new IllegalArgumentException("Priorytet musi być większy od zera.");
    this.priority = priority;
  }

  private void assignDeputy(User principal, User deputy) {
    Objects.requireNonNull(principal, "Zastępowany nie może być pusty.");
    Objects.requireNonNull(deputy, "Zastępujący nie może być pusty.");

    if (principal.equals(deputy))
      throw new IllegalArgumentException("Użytkownik nie może sam się zastępować.");
    this.deputy = deputy;
    this.principal = principal;
    this.assignedAt = Instant.now();
  }

  // --- Publiczne metody ---
  public void updatePriority(int priority){
    applyPriority(priority);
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

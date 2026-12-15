package pl.zpo.dashboard.availability;

import jakarta.persistence.*;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.User;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "absences")
public class Absence extends BaseEntity {
  private static final int MAX_TYPE_LENGTH = 32;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(name = "type", nullable = false, length = MAX_TYPE_LENGTH)
  @Enumerated(EnumType.STRING)
  private AbsenceType type;

  @Column(name = "start_date", nullable = false)
  private LocalDate startDate;

  @Column(name = "end_date", nullable = false)
  private LocalDate endDate;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Absence() {
  }

  public Absence(User user, AbsenceType type, LocalDate startDate, LocalDate endDate,
                 Instant createdAt) {
    applyUser(user);
    applyType(type);
    applyDateRange(startDate, endDate);
    this.createdAt = Objects.requireNonNull(createdAt,
        "Data utworzenia nieobecności " + "jest wymagana.");
  }

  // --- Prywatne metody pomocnicze ---
  private void applyUser(User user) {
    this.user = Objects.requireNonNull(user, "Nie podano użytkownika.");
  }

  private void applyType(AbsenceType type) {
    Objects.requireNonNull(type, "Typ nieobecności jest wymagany.");
    this.type = type;
  }

  private void applyDateRange(LocalDate startDate, LocalDate endDate) {
    Objects.requireNonNull(startDate, "Data początku nieobecności jest wymagana.");
    Objects.requireNonNull(endDate, "Data końca nieobecności jest wymagana.");

    if (endDate.isBefore(startDate))
      throw new IllegalArgumentException("Data końca nieobecności nie może być " +
          "wcześniejsza niż data początku.");
    this.startDate = startDate;
    this.endDate = endDate;
  }

  // --- Publiczne metody domenowe ---
  public boolean covers(LocalDate date) {
    Objects.requireNonNull(date, "Nie podano daty do sprawdzenia.");
    return !date.isBefore(startDate) && !date.isAfter(endDate);
  }

  public void changeDateRange(LocalDate startDate, LocalDate endDate) {
    applyDateRange(startDate, endDate);
  }

  public void changeType(AbsenceType type) {
    applyType(type);
  }

  public LocalDate expectedReturnDate() {
    return endDate.plusDays(1);
  }

  public boolean overlaps(LocalDate otherStart, LocalDate otherEnd) {
    Objects.requireNonNull(otherStart, "Data początku okresu jest wymagana.");
    Objects.requireNonNull(otherEnd, "Data końca okresu jest wymagana.");
    if (otherEnd.isBefore(otherStart)) {
      throw new IllegalArgumentException("Data końca okresu nie może być wcześniejsza " +
          "niż data początku.");
    }
    return !this.startDate.isAfter(otherEnd) && !this.endDate.isBefore(otherStart);
  }

  public User getUser() {
    return user;
  }

  public AbsenceType getType() {
    return type;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}

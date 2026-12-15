package pl.zpo.dashboard.org;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;

import java.time.Instant;
import java.util.*;

/**
 * Pracownik / konto użytkownika w strukturze organizacyjnej
 */
@Entity
@Table(name = "app_users")
public class User extends BaseEntity {

  private static final int MAX_USERNAME_LENGTH = 100;
  private static final int MAX_PASSWORD_HASH_LENGTH = 255;
  private static final int MAX_NAME_LENGTH = 35;

  @Column(name = "username", nullable = false, length = MAX_USERNAME_LENGTH, unique =
      true)
  private String username;

  @Column(name = "password_hash", nullable = false, length = MAX_PASSWORD_HASH_LENGTH)
  private String passwordHash;

  @Column(name = "first_name", nullable = false, length = MAX_NAME_LENGTH)
  private String firstName;

  @Column(name = "last_name", nullable = false, length = MAX_NAME_LENGTH)
  private String lastName;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "department_id", nullable = false)
  private Department department;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "supervisor_id")
  private @Nullable User supervisor;

  @ElementCollection(fetch = FetchType.LAZY)
  @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
  @Column(name = "role", nullable = false, length = 50)
  @Enumerated(EnumType.STRING)
  private Set<Role> roles = new HashSet<>();

  @Column(name = "active", nullable = false)
  private boolean active;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  // Wymagany przez JPA/Hibernate.
  protected User() {
  }

  public User(String username, String passwordHash, String firstName, String lastName,
              Department department, @Nullable User supervisor, Set<Role> roles,
              Instant createdAt) {
    this.applyPersonalData(firstName, lastName);
    this.applyDepartment(department);
    this.applyRoles(roles);
    this.applySupervisor(supervisor);
    this.applyPasswordHash(passwordHash);
    this.applyUsername(username);
    this.createdAt = Objects.requireNonNull(createdAt,
        "Data utworzenia użytkownika " + "jest wymagana.");
    this.active = true;

  }

  // --- Normalizacja (jak NormalizeCode/NormalizeEmail w Client.cs) ---

  public static String normalizeUsername(@Nullable String username) {
    return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
  }

  // --- Metody domenowe (camelCase, bez final, aby działało proxy Hibernate) ---

  public void updatePersonalData(String firstName, String lastName) {
    applyPersonalData(firstName, lastName);
  }

  public void changePasswordHash(String newPasswordHash) {
    applyPasswordHash(newPasswordHash);
  }

  public void changeDepartment(Department newDepartment) {
    applyDepartment(newDepartment);
  }

  public void assignSupervisor(@Nullable User newSupervisor) {
    applySupervisor(newSupervisor);
  }

  public void updateRoles(Set<Role> newRoles) {
    applyRoles(newRoles);
  }

  public void deactivate() {
    this.active = false;
  }

  public void activate() {
    this.active = true;
  }

  public boolean isActive() {
    return active;
  }

  public boolean hasRole(Role role) {
    Objects.requireNonNull(role, "Rola nie może być pusta");
    return this.roles.contains(role);
  }

  public String fullName() {
    return firstName + " " + lastName;
  }

  // --- Gettery  ---

  public String getUsername() {
    return username;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Department getDepartment() {
    return department;
  }

  public @Nullable User getSupervisor() {
    return supervisor;
  }

  public Set<Role> getRoles() {
    return Collections.unmodifiableSet(roles);
  }


  // --- Prywatne metody pomocnicze  ---

  private void applyPersonalData(String firstName, String lastName) {
    this.firstName = requireValidText(firstName, "Imię", MAX_NAME_LENGTH);
    this.lastName = requireValidText(lastName, "Nazwisko", MAX_NAME_LENGTH);
  }

  private void applyDepartment(@Nullable Department newDepartment) {
    Objects.requireNonNull(newDepartment, "Użytkownik musi być przypisany do działu.");
    this.department = newDepartment;
  }

  private void applySupervisor(@Nullable User newSupervisor) {
    if (newSupervisor == null) this.supervisor = null;
    if (this.equals(newSupervisor))
      throw new IllegalArgumentException("Przełożony musi być użytkownikiem, " +
          "użytkownik nie może sam być swoim przełożonym.");
    this.supervisor = newSupervisor;
  }

  private void applyRoles(@Nullable Set<Role> newRoles) {
    if (newRoles == null || newRoles.isEmpty() || newRoles.stream().anyMatch(Objects::isNull))
      throw new IllegalArgumentException("Zbiór ról nie może być pusty.");
    this.roles.clear();
    this.roles.addAll(newRoles);
  }

  private void applyPasswordHash(String passwordHash) {
    this.passwordHash = requireValidText(passwordHash, "Hash hasła",
        MAX_PASSWORD_HASH_LENGTH);

  }

  private void applyUsername(String username) {
    this.username = requireValidUsername(username);
  }

  private static String requireValidUsername(@Nullable String value) {
    var normalized = normalizeUsername(value);
    if (normalized.isBlank())
      throw new IllegalArgumentException("Nazwa użytkownika nie może być pusta.");
    if (normalized.chars().anyMatch(Character::isWhitespace))
      throw new IllegalArgumentException("Nazwa użytkownika nie może zawierać znaków " + "białych.");
    if (normalized.length() > MAX_USERNAME_LENGTH)
      throw new IllegalArgumentException(String.format("Nazwa użytkownika ma " +
          "maksymalną" + " długość %d " + "znaków.", MAX_USERNAME_LENGTH));
    return normalized;
  }

  private static String requireValidText(@Nullable String value, String fieldLabel,
                                         int maxLength) {
    if (value == null)
      throw new IllegalArgumentException(String.format("Pole: '%s' nie może być null",
          fieldLabel));
    var trimmed = value.trim();
    if (trimmed.length() > maxLength || trimmed.isBlank())
      throw new IllegalArgumentException(String.format("Pole: '%s' ma zawierać 1-%d " + "znaków.", fieldLabel, maxLength));
    return trimmed;
  }
}

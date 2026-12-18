package pl.zpo.dashboard.templates;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.Role;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "request_templates")
public class RequestTemplate extends BaseEntity {

  private static final int MAX_NAME_LENGTH = 255;
  private static final int MAX_KIND_LENGTH = 50;
  private static final int MAX_PATH_TYPE_LENGTH = 10;

  @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH, unique = true)
  private String name;

  @Column(name = "description")
  private @Nullable String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "kind", nullable = false, length = MAX_KIND_LENGTH)
  private RequestTemplateKind kind;

  @Enumerated(EnumType.STRING)
  @Column(name = "path_type", nullable = false, length = MAX_PATH_TYPE_LENGTH)
  private RequestTemplatePathType pathType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "fixed_roles", columnDefinition = "jsonb")
  private @Nullable List<Role> fixedRoles;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "fields_definition", nullable = false, columnDefinition = "jsonb")
  private List<FieldDefinition> fieldDefinitions = new ArrayList<>();

  @Column(name = "active", nullable = false)
  private boolean active;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected RequestTemplate() {
  }

  public RequestTemplate(
      String name,
      @Nullable String description,
      RequestTemplateKind kind,
      RequestTemplatePathType pathType,
      @Nullable List<Role> fixedRoles,
      List<FieldDefinition> fieldDefinitions,
      boolean active,
      Instant createdAt
  ) {
    applyName(name);
    applyDescription(description);
    applyPath(pathType, fixedRoles);
    applyKindAndFields(kind, fieldDefinitions);
    this.active = active;
    this.createdAt = Objects.requireNonNull(createdAt, "Data utworzenia szablonu jest wymagana.");
    this.updatedAt = this.createdAt;
  }

  // --- Publiczne metody domenowe ---

  public void update(
      String name,
      @Nullable String description,
      RequestTemplateKind kind,
      RequestTemplatePathType pathType,
      @Nullable List<Role> fixedRoles,
      List<FieldDefinition> fieldDefinitions,
      Instant updatedAt
  ) {
    Instant timestamp = Objects.requireNonNull(updatedAt, "Data aktualizacji szablonu jest wymagana.");
    applyName(name);
    applyDescription(description);
    applyPath(pathType, fixedRoles);
    applyKindAndFields(kind, fieldDefinitions);
    this.updatedAt = timestamp;
  }

  public void activate(Instant updatedAt) {
    this.updatedAt = Objects.requireNonNull(updatedAt, "Data aktualizacji szablonu jest wymagana.");
    this.active = true;
  }

  public void deactivate(Instant updatedAt) {
    this.updatedAt = Objects.requireNonNull(updatedAt, "Data aktualizacji szablonu jest wymagana.");
    this.active = false;
  }

  // --- Gettery ---

  public String getName() {
    return name;
  }

  public @Nullable String getDescription() {
    return description;
  }

  public RequestTemplateKind getKind() {
    return kind;
  }

  public RequestTemplatePathType getPathType() {
    return pathType;
  }

  public List<Role> getFixedRoles() {
    return fixedRoles == null ? List.of() : Collections.unmodifiableList(fixedRoles);
  }

  public List<FieldDefinition> getFieldDefinitions() {
    return Collections.unmodifiableList(fieldDefinitions);
  }

  public boolean isActive() {
    return active;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  // --- Prywatne metody pomocnicze ---

  private void applyName(String name) {
    Objects.requireNonNull(name, "Nazwa szablonu jest wymagana.");
    String trimmed = name.trim();
    if (trimmed.isBlank() || trimmed.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Nazwa szablonu musi mieć od 1 do " + MAX_NAME_LENGTH + " znaków.");
    }
    this.name = trimmed;
  }

  private void applyDescription(@Nullable String description) {
    if (description == null) {
      this.description = null;
      return;
    }
    String trimmed = description.trim();
    this.description = trimmed.isEmpty() ? null : trimmed;
  }

  private void applyPath(RequestTemplatePathType pathType, @Nullable List<Role> fixedRoles) {
    Objects.requireNonNull(pathType, "Typ ścieżki akceptacji jest wymagany.");
    if (pathType == RequestTemplatePathType.DEFAULT) {
      if (fixedRoles != null && !fixedRoles.isEmpty()) {
        throw new IllegalArgumentException(
            "Szablon ze ścieżką domyślną nie może mieć przypisanych stałych ról.");
      }
      this.pathType = pathType;
      this.fixedRoles = null;
      return;
    }

    if (fixedRoles == null || fixedRoles.isEmpty() || fixedRoles.stream().anyMatch(Objects::isNull)) {
      throw new IllegalArgumentException(
          "Szablon ze stałą ścieżką wymaga niepustej listy ról bez wartości null.");
    }
    this.pathType = pathType;
    this.fixedRoles = new ArrayList<>(fixedRoles);
  }

  private void applyKindAndFields(RequestTemplateKind kind, List<FieldDefinition> fieldDefinitions) {
    Objects.requireNonNull(kind, "Rodzaj szablonu jest wymagany.");
    if (fieldDefinitions == null || fieldDefinitions.isEmpty()
        || fieldDefinitions.stream().anyMatch(Objects::isNull)) {
      throw new IllegalArgumentException(
          "Szablon musi definiować co najmniej jedno pole (bez wartości null).");
    }

    Set<String> seenKeys = new HashSet<>();
    long leavePeriodCount = 0;
    for (FieldDefinition field : fieldDefinitions) {
      if (!seenKeys.add(field.key())) {
        throw new IllegalArgumentException("Zduplikowany klucz pola w szablonie: " + field.key());
      }
      if (field instanceof FieldDefinition.DateRangeField range && range.leavePeriod()) {
        leavePeriodCount++;
      }
    }

    if (kind == RequestTemplateKind.LEAVE && leavePeriodCount != 1) {
      throw new IllegalArgumentException(
          "Szablon urlopowy musi zawierać dokładnie jedno pole zakresu dat oznaczone jako okres urlopu.");
    }
    if (kind != RequestTemplateKind.LEAVE && leavePeriodCount > 0) {
      throw new IllegalArgumentException(
          "Tylko szablon urlopowy może zawierać pole oznaczone jako okres urlopu.");
    }

    this.kind = kind;
    this.fieldDefinitions = new ArrayList<>(fieldDefinitions);
  }
}

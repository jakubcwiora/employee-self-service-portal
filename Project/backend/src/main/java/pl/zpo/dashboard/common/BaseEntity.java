package pl.zpo.dashboard.common;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Wspólna klasa bazowa encji JPA z kluczem generowanym przez PostgreSQL (IDENTITY).
 * Zapewnia bezpieczne dla proxy LAZY porównywanie equals/hashCode bez zależności od org.hibernate.*.
 */
@MappedSuperclass
public abstract class BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private @Nullable Long id;

  protected BaseEntity() {
  }

  public @Nullable Long getId() {
    return id;
  }

  @Override
  public final boolean equals(@Nullable Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof BaseEntity other)) {
      return false;
    }
    if (effectiveEntityClass(this) != effectiveEntityClass(other)) {
      return false;
    }
    return this.getId() != null && Objects.equals(this.getId(), other.getId());
  }

  @Override
  public final int hashCode() {
    return effectiveEntityClass(this).hashCode();
  }

  private static Class<?> effectiveEntityClass(Object instance) {
    Class<?> current = instance.getClass();
    while (current != null && current != Object.class) {
      if (current.isAnnotationPresent(Entity.class)) {
        return current;
      }
      current = current.getSuperclass();
    }
    return instance.getClass();
  }
}

package pl.zpo.dashboard.org;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.proxy.HibernateProxy;

import java.time.Instant;
import java.util.Objects;

/**
 * Dział organizacyjny grupujący pracowników (decyzja D-01).
 * Wzorzec encji JPA dla Sprintu 1: konstruktor bezargumentowy protected,
 * walidacja niezmienników w metodach domenowych oraz bezpieczne dla proxy equals/hashCode.
 */
@Entity
@Table(name = "departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 100, unique = true)
    private String name;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Wymagany przez specyfikację JPA/Hibernate (nie używany bezpośrednio w kodzie aplikacyjnym).
    protected Department() {
    }

    public Department(String name, Instant createdAt) {
        this.name = validateName(name);
        this.createdAt = Objects.requireNonNull(createdAt, "Data utworzenia działu jest wymagana.");
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void rename(String newName) {
        this.name = validateName(newName);
    }

    private static String validateName(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            throw new IllegalArgumentException("Nazwa działu nie może być pusta.");
        }
        String normalized = candidate.trim();
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("Nazwa działu nie może przekraczać 100 znaków.");
        }
        return normalized;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null) {
            return false;
        }
        Class<?> oEffectiveClass = o instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : o.getClass();
        Class<?> thisEffectiveClass = this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass()
                : this.getClass();
        if (thisEffectiveClass != oEffectiveClass) {
            return false;
        }
        Department other = (Department) o;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public final int hashCode() {
        return this instanceof HibernateProxy proxy
                ? proxy.getHibernateLazyInitializer().getPersistentClass().hashCode()
                : getClass().hashCode();
    }
}

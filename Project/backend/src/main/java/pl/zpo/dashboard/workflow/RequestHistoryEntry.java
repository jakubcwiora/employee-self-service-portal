package pl.zpo.dashboard.workflow;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.jspecify.annotations.Nullable;
import pl.zpo.dashboard.common.BaseEntity;
import pl.zpo.dashboard.org.User;

import java.time.Instant;
import java.util.Objects;

/**
 * Niemutowalny (append-only) wpis historii obiegu wniosku.
 * <p>
 * Element agregatu {@link Request}: konstruktor ma widoczność package-private,
 * więc nowe wpisy można tworzyć wyłącznie przez korzeń agregatu w pakiecie {@code workflow}.
 */
@Entity
@Table(name = "request_history_entries")
public class RequestHistoryEntry extends BaseEntity {

  private static final int MAX_EVENT_TYPE_LENGTH = 50;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "request_id", nullable = false, updatable = false)
  private Request request;

  @Enumerated(EnumType.STRING)
  @Column(name = "event_type", nullable = false, length = MAX_EVENT_TYPE_LENGTH, updatable = false)
  private HistoryEventType eventType;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "actor_id", updatable = false)
  private @Nullable User actor;

  @Column(name = "comment", updatable = false)
  private @Nullable String comment;

  @Column(name = "occurred_at", nullable = false, updatable = false)
  private Instant occurredAt;

  // Wymagany przez JPA/Hibernate.
  protected RequestHistoryEntry() {
  }

  // Package-private: tworzenie wyłącznie przez korzeń agregatu Request (ochrona niezmienników).
  RequestHistoryEntry(
      Request request,
      HistoryEventType eventType,
      @Nullable User actor,
      @Nullable String comment,
      Instant occurredAt
  ) {
    this.request = Objects.requireNonNull(request, "Wniosek dla wpisu historii jest wymagany.");
    this.eventType = Objects.requireNonNull(eventType, "Typ zdarzenia historii jest wymagany.");
    this.actor = actor;
    this.comment = normalizeComment(comment);
    this.occurredAt = Objects.requireNonNull(occurredAt, "Czas zdarzenia historii jest wymagany.");
  }

  // Brak setterów: historia jest wyłącznie do dopisywania (append-only).

  public Request getRequest() {
    return request;
  }

  public HistoryEventType getEventType() {
    return eventType;
  }

  public @Nullable User getActor() {
    return actor;
  }

  public @Nullable String getComment() {
    return comment;
  }

  public Instant getOccurredAt() {
    return occurredAt;
  }

  private static @Nullable String normalizeComment(@Nullable String comment) {
    if (comment == null) {
      return null;
    }
    String trimmed = comment.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}

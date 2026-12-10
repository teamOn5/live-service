package com.teamon5.livepick.live.infrastructure.mysql.entity;

import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_outbox",
    uniqueConstraints = @UniqueConstraint(columnNames = {"event_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveOutboxEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "event_id", nullable = false, length = 36, updatable = false)
  private UUID eventId;

  @Column(name = "event_type", nullable = false, length = 20, updatable = false)
  private String eventType;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "shop_uuid", nullable = false, length = 36, updatable = false)
  private UUID shopUuid;

  @Column(name = "title", length = 20, updatable = false)
  private String title;

  @Column(name = "scheduled_start_at", updatable = false)
  private LocalDateTime scheduledStartAt;

  @Column(name = "reason", length = 30, updatable = false)
  private String reason;

  @Column(name = "payload", columnDefinition = "TEXT", updatable = false)
  private String payload;

  @Column(name = "occurred_at", nullable = false, updatable = false)
  private LocalDateTime occurredAt;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private LiveOutboxStatus status;

  public LiveOutboxEntity(Long id, UUID eventId, String eventType, UUID liveUuid, UUID shopUuid,
      String title, LocalDateTime scheduledStartAt, String reason, String payload,
      LocalDateTime occurredAt, LiveOutboxStatus status) {
    this.id = id;
    this.eventId = eventId;
    this.eventType = eventType;
    this.liveUuid = liveUuid;
    this.shopUuid = shopUuid;
    this.title = title;
    this.scheduledStartAt = scheduledStartAt;
    this.reason = reason;
    this.payload = payload;
    this.occurredAt = occurredAt;
    this.status = status;
  }
}

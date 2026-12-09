package com.teamon5.livepick.liveview.infrastructure.mysql.entity;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "live_viewer_outbox",
    uniqueConstraints = @UniqueConstraint(columnNames = {"event_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LiveViewerOutboxEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "event_id", nullable = false, length = 36, updatable = false)
  private UUID eventId;

  @Column(name = "event_type", nullable = false, length = 20, updatable = false)
  private String eventType;

  @Column(name = "live_uuid", nullable = false, length = 36, updatable = false)
  private UUID liveUuid;

  @Column(name = "user_id", nullable = false, length = 36, updatable = false)
  private UUID userId;

  @Column(name = "device_id", nullable = false, length = 100, updatable = false)
  private String deviceId;

  @Column(name = "occurred_at", nullable = false, updatable = false)
  private Instant occurredAt;

  @Column(name = "session_uuid", length = 36)
  private UUID sessionId;

  @Column(name = "leave_reason", length = 30, updatable = false)
  private String leaveReason;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private OutboxStatus status;

  public LiveViewerOutboxEntity(Long id, UUID eventId, String eventType, UUID liveUuid,
      UUID userId, String deviceId, Instant occurredAt, UUID sessionId, String leaveReason,
      OutboxStatus status) {
    this.id = id;
    this.eventId = eventId;
    this.eventType = eventType;
    this.liveUuid = liveUuid;
    this.userId = userId;
    this.deviceId = deviceId;
    this.occurredAt = occurredAt;
    this.sessionId = sessionId;
    this.leaveReason = leaveReason;
    this.status = status;
  }
}

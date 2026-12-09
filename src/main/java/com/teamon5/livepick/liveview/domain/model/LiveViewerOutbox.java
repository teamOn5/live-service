package com.teamon5.livepick.liveview.domain.model;

import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class LiveViewerOutbox {

  private Long id;
  private UUID eventId;
  private String eventType;
  private UUID liveUuid;
  private UUID userId;
  private String deviceId;
  private Instant occurredAt;
  private UUID sessionId;
  private String leaveReason;
  private OutboxStatus status;

  // 세션 ID는 Redis 처리가 끝나야 정해진다. 그 전까지는 PENDING으로 두고 릴레이가 읽지 않는다.
  public static LiveViewerOutbox pending(UUID liveUuid, UUID userId, String deviceId,
      Instant occurredAt) {
    return create(LiveEventType.ENTERED, liveUuid, userId, deviceId, occurredAt, null);
  }

  public static LiveViewerOutbox pendingLeft(UUID liveUuid, UUID userId, String deviceId,
      String leaveReason, Instant occurredAt) {
    return create(LiveEventType.LEFT, liveUuid, userId, deviceId, occurredAt,
        Objects.requireNonNull(leaveReason));
  }

  public static LiveViewerOutbox restore(Long id, UUID eventId, String eventType, UUID liveUuid,
      UUID userId, String deviceId, Instant occurredAt, UUID sessionId, String leaveReason,
      OutboxStatus status) {
    LiveViewerOutbox outbox = new LiveViewerOutbox();
    outbox.id = id;
    outbox.eventId = eventId;
    outbox.eventType = eventType;
    outbox.liveUuid = liveUuid;
    outbox.userId = userId;
    outbox.deviceId = deviceId;
    outbox.occurredAt = occurredAt;
    outbox.sessionId = sessionId;
    outbox.leaveReason = leaveReason;
    outbox.status = status;
    return outbox;
  }

  public void markReady(UUID sessionId) {
    this.sessionId = Objects.requireNonNull(sessionId);
    this.status = OutboxStatus.READY;
  }

  public void markSkipped() {
    this.status = OutboxStatus.SKIPPED;
  }

  public void markPublished() {
    this.status = OutboxStatus.PUBLISHED;
  }

  private static LiveViewerOutbox create(String eventType, UUID liveUuid, UUID userId,
      String deviceId, Instant occurredAt, String leaveReason) {
    LiveViewerOutbox outbox = new LiveViewerOutbox();
    outbox.eventId = UUID.randomUUID();
    outbox.eventType = eventType;
    outbox.liveUuid = Objects.requireNonNull(liveUuid);
    outbox.userId = Objects.requireNonNull(userId);
    outbox.deviceId = Objects.requireNonNull(deviceId);
    outbox.occurredAt = Objects.requireNonNull(occurredAt);
    outbox.leaveReason = leaveReason;
    outbox.status = OutboxStatus.PENDING;
    return outbox;
  }
}

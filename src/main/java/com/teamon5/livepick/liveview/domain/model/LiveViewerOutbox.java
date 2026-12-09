package com.teamon5.livepick.liveview.domain.model;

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
  private UUID liveUuid;
  private UUID userId;
  private String deviceId;
  private Instant occurredAt;
  private UUID sessionId;
  private OutboxStatus status;

  // 세션 ID는 Redis 입장 처리가 끝나야 정해진다. 그 전까지는 PENDING으로 두고 릴레이가 읽지 않는다.
  public static LiveViewerOutbox pending(UUID liveUuid, UUID userId, String deviceId,
      Instant occurredAt) {
    LiveViewerOutbox outbox = new LiveViewerOutbox();
    outbox.eventId = UUID.randomUUID();
    outbox.liveUuid = Objects.requireNonNull(liveUuid);
    outbox.userId = Objects.requireNonNull(userId);
    outbox.deviceId = Objects.requireNonNull(deviceId);
    outbox.occurredAt = Objects.requireNonNull(occurredAt);
    outbox.status = OutboxStatus.PENDING;
    return outbox;
  }

  public static LiveViewerOutbox restore(Long id, UUID eventId, UUID liveUuid, UUID userId,
      String deviceId, Instant occurredAt, UUID sessionId, OutboxStatus status) {
    LiveViewerOutbox outbox = new LiveViewerOutbox();
    outbox.id = id;
    outbox.eventId = eventId;
    outbox.liveUuid = liveUuid;
    outbox.userId = userId;
    outbox.deviceId = deviceId;
    outbox.occurredAt = occurredAt;
    outbox.sessionId = sessionId;
    outbox.status = status;
    return outbox;
  }

  public void markReady(UUID sessionId) {
    this.sessionId = Objects.requireNonNull(sessionId);
    this.status = OutboxStatus.READY;
  }

  public void markPublished() {
    this.status = OutboxStatus.PUBLISHED;
  }
}

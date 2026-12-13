package com.teamon5.livepick.live.domain.model;

import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

@Getter
public class LiveOutbox {

  private Long id;
  private final UUID eventId;
  private final String eventType;
  private final UUID liveUuid;
  private final UUID shopUuid;
  private final String title;
  private final LocalDateTime scheduledStartAt;
  private final String reason;
  // 생성 이벤트처럼 본문이 큰 이벤트는 직렬화된 JSON 전체를 담는다. 취소 이벤트는 null이다.
  private final String payload;
  private final LocalDateTime occurredAt;
  private LiveOutboxStatus status;

  private LiveOutbox(Long id, UUID eventId, String eventType, UUID liveUuid, UUID shopUuid,
      String title, LocalDateTime scheduledStartAt, String reason, String payload,
      LocalDateTime occurredAt, LiveOutboxStatus status) {
    this.id = id;
    this.eventId = Objects.requireNonNull(eventId);
    this.eventType = Objects.requireNonNull(eventType);
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.shopUuid = Objects.requireNonNull(shopUuid);
    this.title = title;
    this.scheduledStartAt = scheduledStartAt;
    this.reason = reason;
    this.payload = payload;
    this.occurredAt = Objects.requireNonNull(occurredAt);
    this.status = Objects.requireNonNull(status);
  }

  public static LiveOutbox canceled(UUID liveUuid, UUID shopUuid, String title,
      LocalDateTime scheduledStartAt, String reason, LocalDateTime occurredAt) {
    return new LiveOutbox(null, UUID.randomUUID(), LiveEventType.CANCELED, liveUuid, shopUuid,
        Objects.requireNonNull(title), Objects.requireNonNull(scheduledStartAt),
        Objects.requireNonNull(reason), null, occurredAt, LiveOutboxStatus.READY);
  }

  public static LiveOutbox created(UUID eventId, UUID liveUuid, UUID shopUuid, String payload,
      LocalDateTime occurredAt) {
    return withPayload(LiveEventType.CREATED, eventId, liveUuid, shopUuid, payload, occurredAt);
  }

  public static LiveOutbox started(UUID eventId, UUID liveUuid, UUID shopUuid, String payload,
      LocalDateTime occurredAt) {
    return withPayload(LiveEventType.STARTED, eventId, liveUuid, shopUuid, payload, occurredAt);
  }

  public static LiveOutbox ended(UUID eventId, UUID liveUuid, UUID shopUuid, String payload,
      LocalDateTime occurredAt) {
    return withPayload(LiveEventType.ENDED, eventId, liveUuid, shopUuid, payload, occurredAt);
  }

  private static LiveOutbox withPayload(String eventType, UUID eventId, UUID liveUuid,
      UUID shopUuid, String payload, LocalDateTime occurredAt) {
    return new LiveOutbox(null, eventId, eventType, liveUuid, shopUuid, null, null, null,
        Objects.requireNonNull(payload), occurredAt, LiveOutboxStatus.READY);
  }

  public void markPublished() {
    this.status = LiveOutboxStatus.PUBLISHED;
  }

  public static LiveOutbox restore(Long id, UUID eventId, String eventType, UUID liveUuid,
      UUID shopUuid, String title, LocalDateTime scheduledStartAt, String reason, String payload,
      LocalDateTime occurredAt, LiveOutboxStatus status) {
    return new LiveOutbox(id, eventId, eventType, liveUuid, shopUuid, title, scheduledStartAt,
        reason, payload, occurredAt, status);
  }
}

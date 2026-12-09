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
  private final LocalDateTime occurredAt;
  private LiveOutboxStatus status;

  private LiveOutbox(Long id, UUID eventId, String eventType, UUID liveUuid, UUID shopUuid,
      String title, LocalDateTime scheduledStartAt, String reason, LocalDateTime occurredAt,
      LiveOutboxStatus status) {
    this.id = id;
    this.eventId = Objects.requireNonNull(eventId);
    this.eventType = Objects.requireNonNull(eventType);
    this.liveUuid = Objects.requireNonNull(liveUuid);
    this.shopUuid = Objects.requireNonNull(shopUuid);
    this.title = Objects.requireNonNull(title);
    this.scheduledStartAt = Objects.requireNonNull(scheduledStartAt);
    this.reason = Objects.requireNonNull(reason);
    this.occurredAt = Objects.requireNonNull(occurredAt);
    this.status = Objects.requireNonNull(status);
  }

  public static LiveOutbox canceled(UUID liveUuid, UUID shopUuid, String title,
      LocalDateTime scheduledStartAt, String reason, LocalDateTime occurredAt) {
    return new LiveOutbox(null, UUID.randomUUID(), LiveEventType.CANCELED, liveUuid, shopUuid,
        title, scheduledStartAt, reason, occurredAt, LiveOutboxStatus.READY);
  }

  public void markPublished() {
    this.status = LiveOutboxStatus.PUBLISHED;
  }

  public static LiveOutbox restore(Long id, UUID eventId, String eventType, UUID liveUuid,
      UUID shopUuid, String title, LocalDateTime scheduledStartAt, String reason,
      LocalDateTime occurredAt, LiveOutboxStatus status) {
    return new LiveOutbox(id, eventId, eventType, liveUuid, shopUuid, title, scheduledStartAt,
        reason, occurredAt, status);
  }
}

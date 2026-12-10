package com.teamon5.livepick.live.infrastructure.mysql.mapper;

import com.teamon5.livepick.live.domain.model.LiveOutbox;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveOutboxEntity;

public final class LiveOutboxEntityMapper {

  private LiveOutboxEntityMapper() {
  }

  public static LiveOutboxEntity toEntity(LiveOutbox outbox) {
    return new LiveOutboxEntity(outbox.getId(), outbox.getEventId(), outbox.getEventType(),
        outbox.getLiveUuid(), outbox.getShopUuid(), outbox.getTitle(),
        outbox.getScheduledStartAt(), outbox.getReason(), outbox.getPayload(),
        outbox.getOccurredAt(), outbox.getStatus());
  }

  public static LiveOutbox toDomain(LiveOutboxEntity entity) {
    return LiveOutbox.restore(entity.getId(), entity.getEventId(), entity.getEventType(),
        entity.getLiveUuid(), entity.getShopUuid(), entity.getTitle(),
        entity.getScheduledStartAt(), entity.getReason(), entity.getPayload(),
        entity.getOccurredAt(), entity.getStatus());
  }
}

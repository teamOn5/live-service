package com.teamon5.livepick.liveview.infrastructure.mysql.mapper;

import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewerOutboxEntity;

public final class LiveViewerOutboxEntityMapper {

  private LiveViewerOutboxEntityMapper() {
  }

  public static LiveViewerOutboxEntity toEntity(LiveViewerOutbox outbox) {
    return new LiveViewerOutboxEntity(outbox.getId(), outbox.getEventId(), outbox.getLiveUuid(),
        outbox.getUserId(), outbox.getDeviceId(), outbox.getOccurredAt(), outbox.getSessionId(),
        outbox.getStatus());
  }

  public static LiveViewerOutbox toDomain(LiveViewerOutboxEntity entity) {
    return LiveViewerOutbox.restore(entity.getId(), entity.getEventId(), entity.getLiveUuid(),
        entity.getUserId(), entity.getDeviceId(), entity.getOccurredAt(), entity.getSessionId(),
        entity.getStatus());
  }
}

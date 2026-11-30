package com.teamon5.livepick.liveview.infrastructure.mysql.mapper;

import com.teamon5.livepick.liveview.domain.model.LiveViewHistory;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewHistoryEntity;

public final class LiveViewHistoryEntityMapper {

  private LiveViewHistoryEntityMapper() {
  }

  public static LiveViewHistoryEntity toEntity(LiveViewHistory history) {
    return new LiveViewHistoryEntity(history.getId(), history.getUserId(),
        history.getLiveUuid(), history.getShopId(), history.getFirstViewedAt(),
        history.getLastViewedAt());
  }

  public static LiveViewHistory toDomain(LiveViewHistoryEntity entity) {
    return LiveViewHistory.restore(entity.getId(), entity.getUserId(), entity.getLiveUuid(),
        entity.getShopId(), entity.getFirstViewedAt(), entity.getLastViewedAt());
  }
}

package com.teamon5.livepick.liveview.infrastructure;

import com.teamon5.livepick.liveview.domain.model.LiveViewHistory;

final class LiveViewHistoryEntityMapper {

  private LiveViewHistoryEntityMapper() {
  }

  static LiveViewHistoryEntity toEntity(LiveViewHistory history) {
    return new LiveViewHistoryEntity(history.getId(), history.getUserId(),
        history.getLiveUuid(), history.getShopId(), history.getFirstViewedAt(),
        history.getLastViewedAt());
  }

  static LiveViewHistory toDomain(LiveViewHistoryEntity entity) {
    return LiveViewHistory.restore(entity.getId(), entity.getUserId(), entity.getLiveUuid(),
        entity.getShopId(), entity.getFirstViewedAt(), entity.getLastViewedAt());
  }
}

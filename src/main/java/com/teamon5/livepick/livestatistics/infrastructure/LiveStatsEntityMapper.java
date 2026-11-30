package com.teamon5.livepick.livestatistics.infrastructure;

import com.teamon5.livepick.livestatistics.domain.model.LiveStats;

final class LiveStatsEntityMapper {

  private LiveStatsEntityMapper() {
  }

  static LiveStatsEntity toEntity(LiveStats stats) {
    return new LiveStatsEntity(stats.getLiveUuid(), stats.getPeakViewerCount(),
        stats.getUniqueViewerCount(), stats.getChatCount(), stats.getFinalizedAt());
  }

  static LiveStats toDomain(LiveStatsEntity entity) {
    return LiveStats.create(entity.getLiveUuid(), entity.getPeakViewerCount(),
        entity.getUniqueViewerCount(), entity.getChatCount(), entity.getFinalizedAt());
  }
}

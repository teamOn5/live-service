package com.teamon5.livepick.livestatistics.infrastructure.mysql.mapper;

import com.teamon5.livepick.livestatistics.domain.model.LiveStats;
import com.teamon5.livepick.livestatistics.infrastructure.mysql.entity.LiveStatsEntity;

public final class LiveStatsEntityMapper {

  private LiveStatsEntityMapper() {
  }

  public static LiveStatsEntity toEntity(LiveStats stats) {
    return new LiveStatsEntity(stats.getLiveUuid(), stats.getPeakViewerCount(),
        stats.getUniqueViewerCount(), stats.getChatCount(), stats.getFinalizedAt());
  }

  public static LiveStats toDomain(LiveStatsEntity entity) {
    return LiveStats.create(entity.getLiveUuid(), entity.getPeakViewerCount(),
        entity.getUniqueViewerCount(), entity.getChatCount(), entity.getFinalizedAt());
  }
}

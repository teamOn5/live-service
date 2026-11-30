package com.teamon5.livepick.livereplay.infrastructure;

import com.teamon5.livepick.livereplay.domain.model.LiveReplay;

final class LiveReplayEntityMapper {

  private LiveReplayEntityMapper() {
  }

  static LiveReplayEntity toEntity(LiveReplay replay) {
    return new LiveReplayEntity(replay.getId(), replay.getLiveUuid(), replay.getVideoMediaId(),
        replay.getStatus(), replay.getRetryCount(), replay.getDurationSec(),
        replay.getCreatedAt(), replay.getReadyAt());
  }

  static LiveReplay toDomain(LiveReplayEntity entity) {
    return LiveReplay.restore(entity.getId(), entity.getLiveUuid(), entity.getVideoMediaId(),
        entity.getStatus(), entity.getRetryCount(), entity.getDurationSec(),
        entity.getCreatedAt(), entity.getReadyAt());
  }
}

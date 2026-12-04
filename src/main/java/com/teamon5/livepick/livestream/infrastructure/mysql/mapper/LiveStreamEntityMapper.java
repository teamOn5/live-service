package com.teamon5.livepick.livestream.infrastructure.mysql.mapper;

import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.infrastructure.mysql.entity.LiveStreamEntity;

public final class LiveStreamEntityMapper {

  private LiveStreamEntityMapper() {
  }

  public static LiveStreamEntity toEntity(LiveStream stream) {
    return new LiveStreamEntity(stream.getId(), stream.getLiveUuid(), stream.getStreamKey(),
        stream.getIngestUrl(), stream.getPlaybackUrl(), stream.getChatChannel(),
        stream.getIngestCheckedAt());
  }

  public static LiveStream toDomain(LiveStreamEntity entity) {
    return LiveStream.restore(entity.getId(), entity.getLiveUuid(), entity.getStreamKey(),
        entity.getIngestUrl(), entity.getPlaybackUrl(), entity.getChatChannel(),
        entity.getIngestCheckedAt());
  }
}

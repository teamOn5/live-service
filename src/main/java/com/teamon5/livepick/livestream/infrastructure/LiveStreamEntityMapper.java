package com.teamon5.livepick.livestream.infrastructure;

import com.teamon5.livepick.livestream.domain.model.LiveStream;

final class LiveStreamEntityMapper {

  private LiveStreamEntityMapper() {
  }

  static LiveStreamEntity toEntity(LiveStream stream) {
    return new LiveStreamEntity(stream.getId(), stream.getLiveUuid(), stream.getStreamKey(),
        stream.getIngestUrl(), stream.getPlaybackUrl(), stream.getChatChannel());
  }

  static LiveStream toDomain(LiveStreamEntity entity) {
    return LiveStream.restore(entity.getId(), entity.getLiveUuid(), entity.getStreamKey(),
        entity.getIngestUrl(), entity.getPlaybackUrl(), entity.getChatChannel());
  }
}

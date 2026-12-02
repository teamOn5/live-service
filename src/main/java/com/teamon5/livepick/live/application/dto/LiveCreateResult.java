package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import java.time.LocalDateTime;
import java.util.UUID;

public record LiveCreateResult(
    UUID liveId,
    LiveStatus status,
    LocalDateTime scheduledStartAt,
    LocalDateTime autoCancelAt,
    String streamKey,
    String ingestUrl) {

  public static LiveCreateResult of(Live live, LiveStreamResult stream) {
    return new LiveCreateResult(live.getLiveUuid(), live.getStatus(),
        live.getScheduledStartAt(), live.getAutoCancelAt(), stream.streamKey(),
        stream.ingestUrl());
  }
}

package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.UUID;

public record LiveCreateResult(
    UUID liveId,
    LiveStatus status,
    LocalDateTime scheduledStartAt,
    LocalDateTime autoCancelAt) {

  public static LiveCreateResult from(Live live) {
    return new LiveCreateResult(live.getLiveUuid(), live.getStatus(),
        live.getScheduledStartAt(), live.getAutoCancelAt());
  }
}

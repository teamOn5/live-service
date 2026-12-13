package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.UUID;

public record LiveUpdateResult(
    UUID liveId,
    LiveStatus status,
    Long version,
    LocalDateTime autoCancelAt,
    LocalDateTime updatedAt) {

  public static LiveUpdateResult from(Live live) {
    return new LiveUpdateResult(live.getLiveUuid(), live.getStatus(), live.getVersion(),
        live.getAutoCancelAt(), live.getUpdatedAt());
  }
}

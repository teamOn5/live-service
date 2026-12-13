package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.UUID;

public record LiveCancelResult(
    UUID liveId,
    LiveStatus status,
    LocalDateTime canceledAt) {

  public static LiveCancelResult from(Live live) {
    return new LiveCancelResult(live.getLiveUuid(), live.getStatus(), live.getCanceledAt());
  }
}

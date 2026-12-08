package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveUpdateResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record SellerLiveUpdateResponse(
    UUID liveId,
    LiveStatus status,
    Long version,
    OffsetDateTime autoCancelAt,
    OffsetDateTime updatedAt) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static SellerLiveUpdateResponse from(LiveUpdateResult result) {
    return new SellerLiveUpdateResponse(result.liveId(), result.status(), result.version(),
        toOffset(result.autoCancelAt()), toOffset(result.updatedAt()));
  }

  private static OffsetDateTime toOffset(LocalDateTime time) {
    return time.atZone(LIVE_ZONE).toOffsetDateTime();
  }
}

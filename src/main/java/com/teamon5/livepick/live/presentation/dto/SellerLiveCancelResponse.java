package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveCancelResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record SellerLiveCancelResponse(
    UUID liveId,
    LiveStatus status,
    OffsetDateTime canceledAt) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static SellerLiveCancelResponse from(LiveCancelResult result) {
    return new SellerLiveCancelResponse(result.liveId(), result.status(),
        toOffset(result.canceledAt()));
  }

  private static OffsetDateTime toOffset(LocalDateTime time) {
    return time.atZone(LIVE_ZONE).toOffsetDateTime();
  }
}

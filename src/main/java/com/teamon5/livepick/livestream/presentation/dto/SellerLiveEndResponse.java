package com.teamon5.livepick.livestream.presentation.dto;

import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record SellerLiveEndResponse(
    UUID liveId,
    LiveStatus status,
    LiveEndReason endReason,
    OffsetDateTime endedAt) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static SellerLiveEndResponse from(Live live) {
    return new SellerLiveEndResponse(live.getLiveUuid(), live.getStatus(), live.getEndReason(),
        live.getEndedAt().atZone(LIVE_ZONE).toOffsetDateTime());
  }
}

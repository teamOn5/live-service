package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveCreateResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record SellerLiveCreateResponse(
    UUID liveId,
    LiveStatus status,
    OffsetDateTime scheduledStartAt,
    OffsetDateTime autoCancelAt,
    String streamKey,
    String ingestUrl) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static SellerLiveCreateResponse from(LiveCreateResult result) {
    return new SellerLiveCreateResponse(result.liveId(), result.status(),
        toOffset(result.scheduledStartAt()), toOffset(result.autoCancelAt()),
        result.streamKey(), result.ingestUrl());
  }

  private static OffsetDateTime toOffset(LocalDateTime time) {
    return time.atZone(LIVE_ZONE).toOffsetDateTime();
  }
}

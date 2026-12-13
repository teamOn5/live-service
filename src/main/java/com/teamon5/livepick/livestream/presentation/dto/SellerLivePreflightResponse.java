package com.teamon5.livepick.livestream.presentation.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

public record SellerLivePreflightResponse(
    UUID liveId,
    LiveStatus status,
    OffsetDateTime scheduledStartAt,
    String streamKey,
    String ingestUrl,
    boolean ingestConnected,
    boolean canStart,
    PreflightBlockedReason blockedReason,
    String previewPlaybackUrl) {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  public static SellerLivePreflightResponse from(LivePreflightResult result) {
    return new SellerLivePreflightResponse(result.liveId(), result.status(),
        result.scheduledStartAt().atZone(LIVE_ZONE).toOffsetDateTime(), result.streamKey(),
        result.ingestUrl(), result.ingestConnected(), result.canStart(), result.blockedReason(),
        result.previewPlaybackUrl());
  }
}

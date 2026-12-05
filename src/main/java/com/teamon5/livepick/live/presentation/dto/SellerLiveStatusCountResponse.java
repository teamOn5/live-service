package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.util.Map;

public record SellerLiveStatusCountResponse(
    long all,
    long live,
    long waiting,
    long ended,
    long canceled) {

  public static SellerLiveStatusCountResponse from(Map<LiveStatus, Long> counts) {
    long running = counts.getOrDefault(LiveStatus.RUNNING, 0L);
    long paused = counts.getOrDefault(LiveStatus.PAUSED, 0L);
    long created = counts.getOrDefault(LiveStatus.CREATED, 0L)
        + counts.getOrDefault(LiveStatus.READY, 0L);
    long terminated = counts.getOrDefault(LiveStatus.TERMINATED, 0L);
    long canceled = counts.getOrDefault(LiveStatus.CANCELED, 0L);
    return new SellerLiveStatusCountResponse(
        running + paused + created + terminated + canceled,
        running + paused, created, terminated, canceled);
  }
}

package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.UUID;

public record ShopLiveResult(
    UUID liveId,
    UUID shopId,
    LiveStatus status,
    LocalDateTime scheduledStartAt,
    boolean shopSuspended) {

  public static ShopLiveResult of(Live live, boolean shopSuspended) {
    return new ShopLiveResult(live.getLiveUuid(), live.getShopId(), live.getStatus(),
        live.getScheduledStartAt(), shopSuspended);
  }
}

package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface LiveQueryService {

  LiveListResult search(LiveSearchCondition condition);

  LiveSummary getDetail(UUID liveUuid, UUID userId);

  boolean isWaiting(UUID liveUuid);

  List<UUID> findCreatedLiveUuidsScheduledBefore(LocalDateTime at);

  void requireEditable(UUID liveUuid, UUID shopId);

  LiveStatus getStatus(UUID liveUuid);

  boolean isChatEnabled(UUID liveUuid);

  ShopLiveResult getShopLive(UUID liveUuid);
}

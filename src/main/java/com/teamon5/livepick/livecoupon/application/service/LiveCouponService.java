package com.teamon5.livepick.livecoupon.application.service;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface LiveCouponService {

  void register(UUID liveUuid, List<UUID> couponIds, LocalDateTime createdAt);

  List<LiveCoupon> add(UUID liveUuid, List<UUID> shopCouponUuids);

  List<LiveCoupon> findAll(UUID liveUuid);

  List<LiveCoupon> findAllLocked();


  void unlockReached(UUID liveUuid, Map<UUID, Integer> unlockViewerCounts, long viewerCount,
      LocalDateTime now);

  void remove(UUID liveUuid, UUID shopCouponUuid);
}

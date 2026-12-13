package com.teamon5.livepick.livecoupon.application.service;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface LiveCouponService {

  void register(UUID liveUuid, List<UUID> couponIds, LocalDateTime createdAt);

  List<LiveCoupon> add(UUID liveUuid, List<UUID> shopCouponUuids);

  List<LiveCoupon> findAll(UUID liveUuid);

  List<LiveCoupon> findAllLocked();

  // 공개된 쿠폰만 쇼핑몰 쿠폰 ID → 공개 시각(UTC 순간)으로 돌려준다.
  Map<UUID, Instant> findUnlockedAtByShopCoupon(UUID liveUuid);

  // 라이브 ID → (쇼핑몰 쿠폰 ID → 공개 시각). 공개되지 않은 쿠폰은 빠진다.
  Map<UUID, Map<UUID, Instant>> findUnlockedAtByLive(Collection<UUID> liveUuids);

  void unlockReached(UUID liveUuid, Map<UUID, Integer> unlockViewerCounts, long viewerCount,
      LocalDateTime now);

  void remove(UUID liveUuid, UUID shopCouponUuid);
}

package com.teamon5.livepick.livecoupon.application.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface LiveCouponService {

  void register(UUID liveUuid, List<UUID> couponIds, LocalDateTime createdAt);
}

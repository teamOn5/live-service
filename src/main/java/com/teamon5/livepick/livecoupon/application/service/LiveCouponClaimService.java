package com.teamon5.livepick.livecoupon.application.service;

import com.teamon5.livepick.livecoupon.application.dto.CouponClaimResult;
import java.util.List;
import java.util.UUID;

public interface LiveCouponClaimService {

  List<CouponClaimResult> claim(UUID liveUuid, UUID userId, List<UUID> couponIds);
}

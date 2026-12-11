package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import java.time.Instant;
import java.util.UUID;

public record ShopCouponInfo(
    UUID shopCouponUuid,
    boolean liveCoupon,
    String couponName,
    DiscountType discountType,
    long discountValue,
    Long maxDiscountAmount,
    long minOrderAmount,
    int unlockViewerCount,
    Instant validUntil) {}

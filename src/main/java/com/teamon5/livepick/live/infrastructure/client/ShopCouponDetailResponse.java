package com.teamon5.livepick.live.infrastructure.client;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// coupon-service 내부 쿠폰 상세 응답 중 방송 읽기 모델에 필요한 필드만 받는다.
public record ShopCouponDetailResponse(
    UUID shopCouponId,
    String couponType,
    String couponName,
    String discountType,
    BigDecimal discountAmount,
    BigDecimal discountRate,
    BigDecimal maxDiscountAmount,
    BigDecimal minimumOrderAmount,
    Integer unlockViewerCount,
    LocalDateTime endAt) {}

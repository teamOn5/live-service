package com.teamon5.livepick.livecoupon.infrastructure.mysql.mapper;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;

public final class LiveCouponEntityMapper {

  private LiveCouponEntityMapper() {
  }

  public static LiveCouponEntity toEntity(LiveCoupon coupon) {
    return new LiveCouponEntity(coupon.getId(), coupon.getLiveUuid(), coupon.getCouponId(),
        coupon.getUnlockViewerCount(), coupon.getUnlockedAt(), coupon.getDisplayOrder(),
        coupon.getCreatedAt());
  }

  public static LiveCoupon toDomain(LiveCouponEntity entity) {
    return LiveCoupon.restore(entity.getId(), entity.getLiveUuid(), entity.getCouponId(),
        entity.getUnlockViewerCount(), entity.getUnlockedAt(), entity.getDisplayOrder(),
        entity.getCreatedAt());
  }
}

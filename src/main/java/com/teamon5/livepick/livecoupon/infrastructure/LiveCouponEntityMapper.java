package com.teamon5.livepick.livecoupon.infrastructure;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;

final class LiveCouponEntityMapper {

  private LiveCouponEntityMapper() {
  }

  static LiveCouponEntity toEntity(LiveCoupon coupon) {
    return new LiveCouponEntity(coupon.getId(), coupon.getLiveUuid(), coupon.getCouponId(),
        coupon.getUnlockViewerCount(), coupon.getUnlockedAt(), coupon.getDisplayOrder(),
        coupon.getCreatedAt());
  }

  static LiveCoupon toDomain(LiveCouponEntity entity) {
    return LiveCoupon.restore(entity.getId(), entity.getLiveUuid(), entity.getCouponId(),
        entity.getUnlockViewerCount(), entity.getUnlockedAt(), entity.getDisplayOrder(),
        entity.getCreatedAt());
  }
}

package com.teamon5.livepick.livecoupon.presentation.dto;

import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.util.List;
import java.util.UUID;

public record LiveCouponAddResponse(List<CouponResponse> coupons) {

  public static LiveCouponAddResponse from(List<LiveCoupon> coupons) {
    return new LiveCouponAddResponse(coupons.stream()
        .map(coupon -> new CouponResponse(coupon.getShopCouponUuid()))
        .toList());
  }

  public record CouponResponse(UUID shopCouponUuid) {
  }
}

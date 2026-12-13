package com.teamon5.livepick.livecoupon.presentation.dto;

import com.teamon5.livepick.livecoupon.application.dto.CouponClaimResult;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import java.util.List;
import java.util.UUID;

public record LiveCouponClaimResponse(List<Result> results) {

  public static LiveCouponClaimResponse from(List<CouponClaimResult> claims) {
    return new LiveCouponClaimResponse(claims.stream()
        .map(claim -> new Result(claim.shopCouponUuid(), claim.status()))
        .toList());
  }

  public record Result(UUID couponId, ClaimStatus result) {
  }
}

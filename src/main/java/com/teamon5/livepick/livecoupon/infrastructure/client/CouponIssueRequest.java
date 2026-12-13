package com.teamon5.livepick.livecoupon.infrastructure.client;

import java.util.UUID;

public record CouponIssueRequest(
    UUID requestId,
    UUID shopCouponId,
    UUID userId,
    String source,
    UUID liveId) {

  public static CouponIssueRequest live(UUID requestId, UUID shopCouponId, UUID userId,
      UUID liveId) {
    return new CouponIssueRequest(requestId, shopCouponId, userId, "LIVE", liveId);
  }
}

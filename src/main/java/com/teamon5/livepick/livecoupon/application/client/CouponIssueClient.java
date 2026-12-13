package com.teamon5.livepick.livecoupon.application.client;

import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import java.util.UUID;

public interface CouponIssueClient {

  ClaimStatus issue(UUID requestId, UUID shopCouponId, UUID userId, UUID liveId);
}

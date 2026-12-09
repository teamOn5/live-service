package com.teamon5.livepick.livecoupon.infrastructure.client;

import com.teamon5.livepick.livecoupon.application.client.CouponIssueClient;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// 로컬에는 쿠폰 서비스가 없으므로 발급을 항상 성공으로 본다. 쿠폰 서비스 연동은 local 이외의 프로필에서만 쓴다.
@Component
@Profile("local")
public class LocalCouponIssueClient implements CouponIssueClient {

  @Override
  public ClaimStatus issue(UUID requestId, UUID shopCouponId, UUID userId, UUID liveId) {
    return ClaimStatus.ISSUED;
  }
}

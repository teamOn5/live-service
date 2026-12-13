package com.teamon5.livepick.livecoupon.infrastructure.scheduler;

import com.teamon5.livepick.livecoupon.application.facade.LiveCouponUnlockFacade;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveCouponUnlockScheduler {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveCouponUnlockFacade liveCouponUnlockFacade;

  @Scheduled(fixedDelay = 10_000)
  public void unlockReachedCoupons() {
    liveCouponUnlockFacade.unlockReached(LocalDateTime.now(LIVE_ZONE));
  }
}

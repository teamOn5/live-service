package com.teamon5.livepick.livecoupon.application.facade;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.livecoupon.application.client.LiveCouponLock;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveCouponUnlockFacade {

  private final LiveQueryService liveQueryService;
  private final LiveViewerSessionService liveViewerSessionService;
  private final ShopCouponClient shopCouponClient;
  private final LiveCouponService liveCouponService;
  private final LiveCouponLock liveCouponLock;
  private final TransactionTemplate transactionTemplate;

  // 라이브 하나가 실패해도 나머지 라이브는 계속 처리한다. 실패한 라이브는 다음 주기에 다시 본다.
  public void unlockReached(LocalDateTime now) {
    Map<UUID, List<LiveCoupon>> lockedByLive = liveCouponService.findAllLocked().stream()
        .collect(Collectors.groupingBy(LiveCoupon::getLiveUuid));
    lockedByLive.forEach((liveUuid, coupons) -> {
      try {
        unlockLive(liveUuid, coupons, now);
      } catch (BusinessException ignored) {
        // 쇼핑몰 장애나 락 경합이면 다음 주기에 다시 판정한다.
      }
    });
  }

  // 외부 호출(쇼핑몰 쿠폰 기준값)은 락 밖에서 하고, 시청자 수 확인과 공개 저장만 락 안에서 한다.
  private void unlockLive(UUID liveUuid, List<LiveCoupon> lockedCoupons, LocalDateTime now) {
    if (!liveQueryService.getStatus(liveUuid).isOnAir()) {
      return;
    }
    Map<UUID, Integer> unlockViewerCounts = fetchMissingUnlockViewerCounts(lockedCoupons);
    liveCouponLock.execute(liveUuid, () -> transactionTemplate.execute(status -> {
      long viewerCount = liveViewerSessionService.countViewers(liveUuid).viewerCount();
      liveCouponService.unlockReached(liveUuid, unlockViewerCounts, viewerCount, now);
      return null;
    }));
  }

  private Map<UUID, Integer> fetchMissingUnlockViewerCounts(List<LiveCoupon> coupons) {
    Map<UUID, Integer> unlockViewerCounts = new HashMap<>();
    for (LiveCoupon coupon : coupons) {
      if (coupon.getUnlockViewerCount() != null) {
        continue;
      }
      shopCouponClient.findShopCoupon(coupon.getShopCouponUuid())
          .ifPresent(info -> unlockViewerCounts.put(coupon.getShopCouponUuid(),
              info.unlockViewerCount()));
    }
    return unlockViewerCounts;
  }
}

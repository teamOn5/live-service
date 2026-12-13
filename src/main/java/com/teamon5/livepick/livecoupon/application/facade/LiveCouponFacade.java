package com.teamon5.livepick.livecoupon.application.facade;

import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.livecoupon.application.client.LiveCouponLock;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class LiveCouponFacade {

  private final ShopPermissionService shopPermissionService;
  private final LiveCouponLock liveCouponLock;
  private final TransactionTemplate transactionTemplate;
  private final LiveQueryService liveQueryService;
  private final LiveCouponService liveCouponService;

  // 권한 확인은 외부 호출이라 락 밖에서 한다. 개수 제한·중복 검사부터 커밋까지는
  // 같은 라이브의 다른 쿠폰 변경이 끼어들지 않도록 트랜잭션을 락 안에서 열고 닫는다.
  public List<LiveCoupon> add(UUID shopId, UUID userId, UUID liveUuid,
      List<UUID> shopCouponUuids) {
    shopPermissionService.validateWritable(shopId, userId);
    return liveCouponLock.execute(liveUuid, () -> transactionTemplate.execute(
        status -> addCoupons(shopId, liveUuid, shopCouponUuids)));
  }

  private List<LiveCoupon> addCoupons(UUID shopId, UUID liveUuid, List<UUID> shopCouponUuids) {
    liveQueryService.requireEditable(liveUuid, shopId);
    return liveCouponService.add(liveUuid, shopCouponUuids);
  }

  public void remove(UUID shopId, UUID userId, UUID liveUuid, UUID shopCouponUuid) {
    shopPermissionService.validateWritable(shopId, userId);
    liveCouponLock.execute(liveUuid, () -> transactionTemplate.execute(status -> {
      removeCoupon(shopId, liveUuid, shopCouponUuid);
      return null;
    }));
  }

  private void removeCoupon(UUID shopId, UUID liveUuid, UUID shopCouponUuid) {
    liveQueryService.requireEditable(liveUuid, shopId);
    liveCouponService.remove(liveUuid, shopCouponUuid);
  }
}

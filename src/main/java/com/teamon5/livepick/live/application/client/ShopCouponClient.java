package com.teamon5.livepick.live.application.client;

import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import java.util.Optional;
import java.util.UUID;

public interface ShopCouponClient {

  // 쿠폰이 없으면 빈 값을 준다. 일시적인 외부 장애는 BusinessException으로 알린다.
  Optional<ShopCouponInfo> findShopCoupon(UUID shopCouponUuid);
}

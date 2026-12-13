package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.type.ShopRole;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.client.ShopInfoClient;
import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import com.teamon5.livepick.live.application.dto.ShopInfo;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// shop-service 없이 라이브 흐름을 확인하는 프로필용 구현이다. 모든 쇼핑몰은 정상 운영 중이고 판매자는 오너로 본다.
// 쿠폰 공개 기준은 1명이라 시청자가 한 명만 들어와도 공개되도록 낮게 둔다.
@Component
@Profile("shop-stub")
public class ShopStubClient implements ShopAuthorizationClient, ShopInfoClient, ShopCouponClient {

  private static final int STUB_UNLOCK_VIEWER_COUNT = 1;

  @Override
  public Optional<ShopRole> findShopRole(UUID shopId, UUID userId) {
    return Optional.of(ShopRole.OWNER);
  }

  @Override
  public Optional<ShopInfo> findShop(UUID shopUuid) {
    return Optional.of(new ShopInfo(shopUuid, "스텁 쇼핑몰", ShopStatus.ACTIVE));
  }

  @Override
  public Optional<ShopCouponInfo> findShopCoupon(UUID shopCouponUuid) {
    return Optional.of(new ShopCouponInfo(shopCouponUuid, true, "스텁 라이브 쿠폰",
        DiscountType.AMOUNT, 1000L, null, 0L, STUB_UNLOCK_VIEWER_COUNT, null));
  }
}

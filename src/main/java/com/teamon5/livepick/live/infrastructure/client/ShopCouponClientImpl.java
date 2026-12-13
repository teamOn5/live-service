package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.dto.ShopCouponInfo;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import feign.FeignException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!shop-stub")
@RequiredArgsConstructor
public class ShopCouponClientImpl implements ShopCouponClient {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final ShopCouponFeignClient shopCouponFeignClient;

  @Override
  public Optional<ShopCouponInfo> findShopCoupon(UUID shopCouponUuid) {
    try {
      return Optional.ofNullable(shopCouponFeignClient.getShopCoupon(shopCouponUuid).data())
          .map(ShopCouponClientImpl::toInfo);
    } catch (FeignException.NotFound e) {
      return Optional.empty();
    } catch (FeignException e) {
      throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
    }
  }

  // coupon-service는 정액을 FIXED, 정률을 PERCENT로 준다. 읽기 모델은 정액을 AMOUNT로 쓰므로 바꾼다.
  // 정률이면 할인율을, 정액이면 할인 금액을 할인 값으로 쓴다.
  private static ShopCouponInfo toInfo(ShopCouponDetailResponse response) {
    boolean percent = "PERCENT".equals(response.discountType());
    DiscountType discountType = percent ? DiscountType.PERCENT : DiscountType.AMOUNT;
    BigDecimal discountValue = percent ? response.discountRate() : response.discountAmount();
    return new ShopCouponInfo(
        response.shopCouponId(),
        "LIVE".equals(response.couponType()),
        response.couponName(),
        discountType,
        toLong(discountValue),
        response.maxDiscountAmount() == null ? null : toLong(response.maxDiscountAmount()),
        toLong(response.minimumOrderAmount()),
        response.unlockViewerCount() == null ? 0 : response.unlockViewerCount(),
        toInstant(response.endAt()));
  }

  private static long toLong(BigDecimal value) {
    return value == null ? 0L : value.longValue();
  }

  private static Instant toInstant(LocalDateTime dateTime) {
    return dateTime == null ? null : dateTime.atZone(LIVE_ZONE).toInstant();
  }
}

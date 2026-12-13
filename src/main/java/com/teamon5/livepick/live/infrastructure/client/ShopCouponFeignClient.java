package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.web.response.ApiResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "coupon-service", contextId = "shopCouponFeignClient",
    url = "${COUPON_SERVICE_URL:}")
public interface ShopCouponFeignClient {

  @GetMapping("/internal/v1/coupons/shops/{shopCouponId}")
  ApiResponse<ShopCouponDetailResponse> getShopCoupon(
      @PathVariable("shopCouponId") UUID shopCouponId);
}

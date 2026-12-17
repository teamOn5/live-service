package com.teamon5.livepick.livecoupon.infrastructure.client;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "coupon-service", url = "${COUPON_SERVICE_URL:}")
public interface CouponFeignClient {

  @PostMapping("/internal/v1/shop-coupons/{shopCouponId}/claims")
  ResponseEntity<Void> issue(@PathVariable("shopCouponId") UUID shopCouponId,
      @RequestBody CouponIssueRequest request);
}

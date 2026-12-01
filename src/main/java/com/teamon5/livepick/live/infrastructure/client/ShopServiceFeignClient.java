package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.web.response.ApiResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "shop-service")
public interface ShopServiceFeignClient {

  @GetMapping("/internal/v1/shops/{shopId}/managers/{userId}")
  ApiResponse<Boolean> isShopManager(@PathVariable("shopId") UUID shopId,
      @PathVariable("userId") UUID userId);
}

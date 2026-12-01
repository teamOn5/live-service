package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import feign.FeignException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
@RequiredArgsConstructor
public class ShopAuthorizationFeignAdapter implements ShopAuthorizationClient {

  private final ShopServiceFeignClient shopServiceFeignClient;

  @Override
  public boolean isShopManager(UUID shopId, UUID userId) {
    try {
      ApiResponse<Boolean> response = shopServiceFeignClient.isShopManager(shopId, userId);
      return response != null && Boolean.TRUE.equals(response.data());
    } catch (FeignException e) {
      throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
    }
  }
}

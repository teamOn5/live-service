package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.type.ShopRole;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import feign.FeignException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
@RequiredArgsConstructor
public class ShopAuthorizationClientImpl implements ShopAuthorizationClient {

  private final ShopFeignClient shopFeignClient;

  @Override
  public Optional<ShopRole> findShopRole(UUID shopId, UUID userId) {
    try {
      return Optional.ofNullable(shopFeignClient.getPermission(shopId, userId).getBody())
          .map(ApiResponse::data)
          .map(ShopPermissionResponse::shopRole);
    } catch (FeignException.NotFound | FeignException.Forbidden e) {
      // 쇼핑몰 관리자가 아니면 shop-service가 역할 대신 403·404로 응답한다.
      return Optional.empty();
    } catch (FeignException e) {
      throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
    }
  }
}

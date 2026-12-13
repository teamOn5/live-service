package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.client.ShopInfoClient;
import com.teamon5.livepick.live.application.dto.ShopInfo;
import feign.FeignException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!shop-stub")
@RequiredArgsConstructor
public class ShopInfoClientImpl implements ShopInfoClient {

  private final ShopFeignClient shopFeignClient;

  @Override
  public Optional<ShopInfo> findShop(UUID shopUuid) {
    try {
      return Optional.ofNullable(shopFeignClient.getShop(shopUuid).getBody())
          .map(body -> new ShopInfo(body.shopUuid(), body.shopName(), body.shopStatus()));
    } catch (FeignException.NotFound e) {
      return Optional.empty();
    } catch (FeignException e) {
      throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
    }
  }
}

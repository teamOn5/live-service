package com.teamon5.livepick.live.infrastructure.client;

import com.msa.common.core.type.ShopRole;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// 로컬에서는 shop-service 없이 판매자 API를 확인할 수 있도록 항상 오너로 본다.
@Component
@Profile("local")
public class LocalShopAuthorizationClient implements ShopAuthorizationClient {

  @Override
  public Optional<ShopRole> findShopRole(UUID shopId, UUID userId) {
    return Optional.of(ShopRole.OWNER);
  }
}

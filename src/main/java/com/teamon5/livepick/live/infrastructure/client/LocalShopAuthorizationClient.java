package com.teamon5.livepick.live.infrastructure.client;

import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalShopAuthorizationClient implements ShopAuthorizationClient {

  @Override
  public boolean isShopManager(UUID shopId, UUID userId) {
    return true;
  }
}

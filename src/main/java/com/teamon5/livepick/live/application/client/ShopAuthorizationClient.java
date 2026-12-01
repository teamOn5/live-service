package com.teamon5.livepick.live.application.client;

import java.util.UUID;

public interface ShopAuthorizationClient {

  boolean isShopManager(UUID shopId, UUID userId);
}

package com.teamon5.livepick.live.application.client;

import com.msa.common.core.type.ShopRole;
import java.util.Optional;
import java.util.UUID;

public interface ShopAuthorizationClient {

  Optional<ShopRole> findShopRole(UUID shopId, UUID userId);
}

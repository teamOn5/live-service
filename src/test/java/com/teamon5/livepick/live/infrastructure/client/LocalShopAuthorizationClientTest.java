package com.teamon5.livepick.live.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.msa.common.core.type.ShopRole;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LocalShopAuthorizationClientTest {

  @Test
  void 로컬에서는_항상_오너를_반환한다() {
    assertThat(new LocalShopAuthorizationClient().findShopRole(UUID.randomUUID(),
        UUID.randomUUID())).contains(ShopRole.OWNER);
  }
}

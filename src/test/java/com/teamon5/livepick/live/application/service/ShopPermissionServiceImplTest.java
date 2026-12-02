package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.type.ShopRole;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShopPermissionServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final ShopAuthorizationClient client = mock(ShopAuthorizationClient.class);
  private final ShopPermissionService service = new ShopPermissionServiceImpl(client);

  @Test
  void 오너는_생성할_수_있다() {
    when(client.findShopRole(SHOP_ID, USER_ID)).thenReturn(Optional.of(ShopRole.OWNER));

    assertThatCode(() -> service.validateWritable(SHOP_ID, USER_ID))
        .doesNotThrowAnyException();
  }

  @Test
  void 관리자도_생성할_수_있다() {
    when(client.findShopRole(SHOP_ID, USER_ID)).thenReturn(Optional.of(ShopRole.MEMBER));

    assertThatCode(() -> service.validateWritable(SHOP_ID, USER_ID))
        .doesNotThrowAnyException();
  }

  @Test
  void 쇼핑몰_역할이_없으면_403() {
    when(client.findShopRole(SHOP_ID, USER_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.validateWritable(SHOP_ID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.FORBIDDEN);
  }
}

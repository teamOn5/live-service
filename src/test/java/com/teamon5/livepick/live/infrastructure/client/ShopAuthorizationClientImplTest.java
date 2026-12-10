package com.teamon5.livepick.live.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.type.ShopRole;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.application.client.ShopAuthorizationClient;
import feign.FeignException;
import feign.Request;
import feign.Request.HttpMethod;
import feign.Response;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class ShopAuthorizationClientImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final ShopFeignClient feignClient = mock(ShopFeignClient.class);
  private final ShopAuthorizationClient client = new ShopAuthorizationClientImpl(feignClient);

  @Test
  void 응답의_쇼핑몰_역할을_반환한다() {
    when(feignClient.getPermission(SHOP_ID, USER_ID))
        .thenReturn(ResponseEntity.ok(ApiResponse.ok(new ShopPermissionResponse(ShopRole.OWNER))));

    assertThat(client.findShopRole(SHOP_ID, USER_ID)).contains(ShopRole.OWNER);
  }

  @Test
  void shop_service가_403이나_404로_응답하면_역할이_없다() {
    when(feignClient.getPermission(SHOP_ID, USER_ID)).thenThrow(error(404), error(403));

    assertThat(client.findShopRole(SHOP_ID, USER_ID)).isEmpty();
    assertThat(client.findShopRole(SHOP_ID, USER_ID)).isEmpty();
  }

  @Test
  void shop_service가_그_외_오류로_응답하면_502() {
    when(feignClient.getPermission(SHOP_ID, USER_ID)).thenThrow(error(500));

    assertThatThrownBy(() -> client.findShopRole(SHOP_ID, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.EXTERNAL_SERVICE_ERROR);
  }

  private FeignException error(int status) {
    Request request = Request.create(HttpMethod.GET, "/permissions", Map.of(), null,
        StandardCharsets.UTF_8, null);
    return FeignException.errorStatus("ShopFeignClient#getPermission",
        Response.builder().status(status).reason("error").request(request).headers(Map.of())
            .build());
  }
}

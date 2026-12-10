package com.teamon5.livepick.livecoupon.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.web.exception.GlobalExceptionHandler;
import com.teamon5.livepick.livecoupon.application.facade.LiveCouponFacade;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SellerLiveCouponControllerTest {

  private static final String URL = "/api/v1/seller/shops/{shopId}/lives/{liveId}/coupons";
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();

  private final LiveCouponFacade facade = mock(LiveCouponFacade.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new SellerLiveCouponController(facade)).setCustomArgumentResolvers(new CurrentUserArgumentResolver())
        .setControllerAdvice(new GlobalExceptionHandler()).build();

  @Test
  void 쿠폰을_추가하면_201과_추가한_쿠폰을_응답한다() throws Exception {
    UUID coupon = UUID.randomUUID();
    when(facade.add(SHOP_ID, USER_ID, LIVE_ID, List.of(coupon))).thenReturn(List.of(
        new LiveCoupon(LIVE_ID, coupon, 0, LocalDateTime.of(2026, 12, 1, 9, 0))));

    mockMvc.perform(post(URL, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"shopCouponUuids\": [\"" + coupon + "\"]}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.data.coupons[0].shopCouponUuid").value(coupon.toString()));
  }

  @Test
  void 쿠폰_목록이_비어_있으면_400() throws Exception {
    mockMvc.perform(post(URL, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"shopCouponUuids\": []}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }

  @Test
  void 쿠폰이_5개를_넘으면_400() throws Exception {
    String coupons = String.join(",", List.of(1, 2, 3, 4, 5, 6).stream()
        .map(i -> "\"" + UUID.randomUUID() + "\"")
        .toList());

    mockMvc.perform(post(URL, SHOP_ID, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"shopCouponUuids\": [" + coupons + "]}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(facade);
  }

  @Test
  void 사용자_헤더가_없으면_401() throws Exception {
    mockMvc.perform(post(URL, SHOP_ID, LIVE_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"shopCouponUuids\": [\"" + UUID.randomUUID() + "\"]}"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(facade);
  }

  @Test
  void 쿠폰을_삭제하면_200을_응답한다() throws Exception {
    UUID coupon = UUID.randomUUID();

    mockMvc.perform(delete(URL + "/{couponId}", SHOP_ID, LIVE_ID, coupon)
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk());
    verify(facade).remove(SHOP_ID, USER_ID, LIVE_ID, coupon);
  }
}

package com.teamon5.livepick.livecoupon.presentation.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.web.exception.GlobalExceptionHandler;
import com.teamon5.livepick.livecoupon.application.dto.CouponClaimResult;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponClaimService;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class LiveCouponClaimControllerTest {

  private static final String URL = "/api/v1/lives/{liveId}/coupon-claims";
  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveCouponClaimService service = mock(LiveCouponClaimService.class);
  private final MockMvc mockMvc =
      MockMvcBuilders.standaloneSetup(new LiveCouponClaimController(service)).setCustomArgumentResolvers(new CurrentUserArgumentResolver())
        .setControllerAdvice(new GlobalExceptionHandler()).build();

  @Test
  void 쿠폰_목록을_주면_쿠폰별_결과를_200으로_응답한다() throws Exception {
    UUID coupon = UUID.randomUUID();
    when(service.claim(LIVE_ID, USER_ID, List.of(coupon)))
        .thenReturn(List.of(new CouponClaimResult(coupon, ClaimStatus.ISSUED)));

    mockMvc.perform(post(URL, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"couponIds\": [\"" + coupon + "\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.results[0].couponId").value(coupon.toString()))
        .andExpect(jsonPath("$.data.results[0].result").value("ISSUED"));
  }

  @Test
  void 쿠폰_목록이_비어_있으면_공개된_쿠폰_전부를_요청한다() throws Exception {
    when(service.claim(LIVE_ID, USER_ID, List.of())).thenReturn(List.of());

    mockMvc.perform(post(URL, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"couponIds\": []}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.results").isEmpty());
  }

  @Test
  void 본문이_없으면_쿠폰_목록을_비운_것으로_보고_200으로_응답한다() throws Exception {
    when(service.claim(LIVE_ID, USER_ID, null)).thenReturn(List.of());

    mockMvc.perform(post(URL, LIVE_ID)
            .header("X-Account-Id", USER_ID))
        .andExpect(status().isOk());
  }

  @Test
  void 잠긴_쿠폰은_LOCKED로_응답한다() throws Exception {
    UUID coupon = UUID.randomUUID();
    when(service.claim(LIVE_ID, USER_ID, List.of(coupon)))
        .thenReturn(List.of(new CouponClaimResult(coupon, ClaimStatus.LOCKED)));

    mockMvc.perform(post(URL, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"couponIds\": [\"" + coupon + "\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.results[0].result").value("LOCKED"));
  }

  @Test
  void 쿠폰이_5개를_넘으면_400() throws Exception {
    String coupons = String.join(",", List.of(1, 2, 3, 4, 5, 6).stream()
        .map(i -> "\"" + UUID.randomUUID() + "\"")
        .toList());

    mockMvc.perform(post(URL, LIVE_ID)
            .header("X-Account-Id", USER_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"couponIds\": [" + coupons + "]}"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  @Test
  void 사용자_헤더가_없으면_401() throws Exception {
    mockMvc.perform(post(URL, LIVE_ID)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"couponIds\": [\"" + UUID.randomUUID() + "\"]}"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(service);
  }
}

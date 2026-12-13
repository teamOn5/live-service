package com.teamon5.livepick.livecoupon.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livecoupon.application.client.CouponIssueClient;
import com.teamon5.livepick.livecoupon.application.dto.CouponClaimResult;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.domain.model.LiveCoupon;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveCouponClaimServiceImplTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final UUID USER_UUID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 20, 0);

  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private final LiveCouponService liveCouponService = mock(LiveCouponService.class);
  private final CouponIssueClient couponIssueClient = mock(CouponIssueClient.class);
  private final LiveCouponClaimService service = new LiveCouponClaimServiceImpl(
      liveQueryService, liveCouponService, couponIssueClient);

  @Test
  void 방송_중이_아니면_409() {
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.CREATED);

    assertThatThrownBy(() -> service.claim(LIVE_UUID, USER_UUID, List.of()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.LIVE_COUPON_CLAIM_NOT_ON_AIR);
    verifyNoInteractions(couponIssueClient);
  }

  @Test
  void 라이브에_연결되지_않은_쿠폰을_요청하면_404() {
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.RUNNING);
    when(liveCouponService.findAll(LIVE_UUID)).thenReturn(List.of());

    assertThatThrownBy(() -> service.claim(LIVE_UUID, USER_UUID, List.of(UUID.randomUUID())))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.LIVE_COUPON_NOT_LINKED);
    verifyNoInteractions(couponIssueClient);
  }

  @Test
  void 잠긴_쿠폰은_발급_요청하지_않고_LOCKED로_응답한다() {
    UUID coupon = UUID.randomUUID();
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.RUNNING);
    when(liveCouponService.findAll(LIVE_UUID)).thenReturn(List.of(locked(coupon)));

    List<CouponClaimResult> results = service.claim(LIVE_UUID, USER_UUID, List.of(coupon));

    assertThat(results).containsExactly(new CouponClaimResult(coupon, ClaimStatus.LOCKED));
    verifyNoInteractions(couponIssueClient);
  }

  @Test
  void 공개된_쿠폰은_발급_결과를_그대로_돌려준다() {
    UUID coupon = UUID.randomUUID();
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.PAUSED);
    when(liveCouponService.findAll(LIVE_UUID)).thenReturn(List.of(unlocked(coupon)));
    when(couponIssueClient.issue(any(), eq(coupon), eq(USER_UUID), eq(LIVE_UUID)))
        .thenReturn(ClaimStatus.ISSUED);

    List<CouponClaimResult> results = service.claim(LIVE_UUID, USER_UUID, List.of(coupon));

    assertThat(results).containsExactly(new CouponClaimResult(coupon, ClaimStatus.ISSUED));
  }

  @Test
  void 같은_라이브_유저_쿠폰이면_요청_id가_항상_같다() {
    UUID coupon = UUID.randomUUID();
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.RUNNING);
    when(liveCouponService.findAll(LIVE_UUID)).thenReturn(List.of(unlocked(coupon)));
    when(couponIssueClient.issue(any(), any(), any(), any())).thenReturn(ClaimStatus.ISSUED);

    service.claim(LIVE_UUID, USER_UUID, List.of(coupon));
    service.claim(LIVE_UUID, USER_UUID, List.of(coupon));

    ArgumentCaptor<UUID> requestIds = ArgumentCaptor.forClass(UUID.class);
    verify(couponIssueClient, times(2)).issue(requestIds.capture(), any(), any(), any());
    assertThat(requestIds.getAllValues().get(0)).isEqualTo(requestIds.getAllValues().get(1));
  }

  @Test
  void 쿠폰_목록이_비어_있으면_공개된_쿠폰만_받는다() {
    UUID unlockedCoupon = UUID.randomUUID();
    when(liveQueryService.getStatus(LIVE_UUID)).thenReturn(LiveStatus.RUNNING);
    when(liveCouponService.findAll(LIVE_UUID))
        .thenReturn(List.of(unlocked(unlockedCoupon), locked(UUID.randomUUID())));
    when(couponIssueClient.issue(any(), any(), any(), any())).thenReturn(ClaimStatus.ISSUED);

    List<CouponClaimResult> results = service.claim(LIVE_UUID, USER_UUID, null);

    assertThat(results).extracting(CouponClaimResult::shopCouponUuid)
        .containsExactly(unlockedCoupon);
    verify(couponIssueClient, times(1)).issue(any(), any(), any(), any());
  }

  private LiveCoupon unlocked(UUID shopCouponUuid) {
    return LiveCoupon.restore(1L, LIVE_UUID, shopCouponUuid, 3, NOW, 0, NOW);
  }

  private LiveCoupon locked(UUID shopCouponUuid) {
    return LiveCoupon.restore(2L, LIVE_UUID, shopCouponUuid, 3, null, 1, NOW);
  }
}

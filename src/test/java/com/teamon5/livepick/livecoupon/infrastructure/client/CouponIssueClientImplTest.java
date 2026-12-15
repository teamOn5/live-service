package com.teamon5.livepick.livecoupon.infrastructure.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.livecoupon.application.client.CouponIssueClient;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import feign.FeignException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class CouponIssueClientImplTest {

  private final CouponFeignClient feignClient = mock(CouponFeignClient.class);
  private final CouponIssueClient client = new CouponIssueClientImpl(feignClient);

  @Test
  void 연결_실패가_재시도_후_성공하면_발급_결과를_돌려준다() {
    FeignException connectionFailure = feignError(-1);
    when(feignClient.issue(any(), any())).thenThrow(connectionFailure)
        .thenThrow(connectionFailure)
        .thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());

    ClaimStatus status = issue();

    assertThat(status).isEqualTo(ClaimStatus.ISSUED);
    verify(feignClient, times(3)).issue(any(), any());
  }

  @Test
  void 서버_오류가_세_번_모두_나면_502로_응답한다() {
    FeignException serverError = feignError(500);
    when(feignClient.issue(any(), any())).thenThrow(serverError);

    assertThatThrownBy(this::issue)
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.EXTERNAL_SERVICE_ERROR);
    verify(feignClient, times(3)).issue(any(), any());
  }

  @Test
  void 인당_제한이나_수량_소진이면_재시도하지_않고_409로_응답한다() {
    FeignException conflict = feignError(409);
    when(feignClient.issue(any(), any())).thenThrow(conflict);

    assertThatThrownBy(this::issue)
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.LIVE_COUPON_CLAIM_REJECTED);
    verify(feignClient, times(1)).issue(any(), any());
  }

  @Test
  void 받을_수_없는_쿠폰이면_재시도하지_않고_400으로_응답한다() {
    FeignException badRequest = feignError(400);
    when(feignClient.issue(any(), any())).thenThrow(badRequest);

    assertThatThrownBy(this::issue)
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveCouponErrorCode.LIVE_COUPON_NOT_CLAIMABLE);
    verify(feignClient, times(1)).issue(any(), any());
  }

  @Test
  void 쿠폰_ID를_경로_변수로_쿠폰_서비스에_보낸다() {
    UUID shopCouponId = UUID.randomUUID();
    when(feignClient.issue(any(), any()))
        .thenReturn(ResponseEntity.status(HttpStatus.CREATED).build());

    client.issue(UUID.randomUUID(), shopCouponId, UUID.randomUUID(), UUID.randomUUID());

    verify(feignClient).issue(eq(shopCouponId), any());
  }

  @Test
  void 같은_요청을_다시_받으면_200으로_이미_발급됨을_돌려준다() {
    when(feignClient.issue(any(), any())).thenReturn(ResponseEntity.ok().build());

    assertThat(issue()).isEqualTo(ClaimStatus.ALREADY_ISSUED);
  }

  private ClaimStatus issue() {
    return client.issue(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID());
  }

  private FeignException feignError(int status) {
    FeignException exception = mock(FeignException.class);
    when(exception.status()).thenReturn(status);
    return exception;
  }
}

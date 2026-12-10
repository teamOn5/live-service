package com.teamon5.livepick.livecoupon.infrastructure.client;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livecoupon.application.client.CouponIssueClient;
import com.teamon5.livepick.livecoupon.domain.enums.ClaimStatus;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import feign.FeignException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@Profile("!local")
@RequiredArgsConstructor
public class CouponIssueClientImpl implements CouponIssueClient {

  private static final int MAX_ATTEMPTS = 3;

  private final CouponFeignClient couponFeignClient;

  @Override
  public ClaimStatus issue(UUID requestId, UUID shopCouponId, UUID userId, UUID liveId) {
    CouponIssueRequest request = CouponIssueRequest.live(requestId, shopCouponId, userId, liveId);
    FeignException lastFailure = null;
    for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
      try {
        return toStatus(couponFeignClient.issue(request));
      } catch (FeignException e) {
        if (!isRetryable(e)) {
          throw toBusinessException(e);
        }
        lastFailure = e;
      }
    }
    throw new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, lastFailure);
  }

  // 쿠폰 서비스는 처음 발급이면 201, 같은 요청을 다시 받으면 200으로 기존 결과를 돌려준다.
  private ClaimStatus toStatus(ResponseEntity<ApiResponse<Void>> response) {
    if (response.getStatusCode().isSameCodeAs(HttpStatus.OK)) {
      return ClaimStatus.ALREADY_ISSUED;
    }
    return ClaimStatus.ISSUED;
  }

  // 연결 실패·타임아웃(상태 없음)과 5xx만 재시도한다. 4xx는 같은 요청이 또 실패하므로 바로 응답한다.
  private boolean isRetryable(FeignException e) {
    return e.status() == -1 || e.status() >= 500;
  }

  private BusinessException toBusinessException(FeignException e) {
    if (e.status() == HttpStatus.BAD_REQUEST.value()) {
      return new BusinessException(LiveCouponErrorCode.LIVE_COUPON_NOT_CLAIMABLE, e);
    }
    if (e.status() == HttpStatus.CONFLICT.value()) {
      return new BusinessException(LiveCouponErrorCode.LIVE_COUPON_CLAIM_REJECTED, e);
    }
    return new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_ERROR, e);
  }
}

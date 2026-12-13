package com.teamon5.livepick.livecoupon.presentation.controller.docs;

import com.msa.common.auth.AuthUser;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponClaimRequest;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponClaimResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "라이브 쿠폰 받기", description = "시청자 라이브 쿠폰 받기 API")
public interface LiveCouponClaimControllerDocs {

  @Operation(summary = "라이브 쿠폰 받기",
      description = "방송 중(RUNNING·PAUSED)이고 공개된 쿠폰만 받을 수 있다. 쿠폰 목록을 비우면 공개된 쿠폰을 "
          + "모두 받는다. 이미 받은 쿠폰은 ALREADY_ISSUED로 응답한다. 잠긴 쿠폰은 LOCKED로 응답한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "쿠폰별 결과(ISSUED·ALREADY_ISSUED·LOCKED)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "쿠폰 목록이 5개를 넘음, 쿠폰 서비스에서 받을 수 없는 쿠폰(LIVE40010)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없음(LIVE4040), 라이브에 연결되지 않은 쿠폰(LIVE4044)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 중이 아님(LIVE40910), 인당 제한 또는 수량 소진(LIVE40911)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502",
          description = "쿠폰 서비스 호출이 재시도 후에도 실패함")
  })
  ResponseEntity<ApiResponse<LiveCouponClaimResponse>> claim(
      @Parameter(hidden = true) AuthUser user,
      @Parameter(description = "라이브 ID") UUID liveId,
      LiveCouponClaimRequest request);
}

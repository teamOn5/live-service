package com.teamon5.livepick.livecoupon.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponAddRequest;
import com.teamon5.livepick.livecoupon.presentation.dto.LiveCouponAddResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브 쿠폰", description = "판매자 라이브 쿠폰 관리 API")
public interface SellerLiveCouponControllerDocs {

  @Operation(summary = "라이브 쿠폰 추가",
      description = "방송 대기 중(CREATED)인 라이브에 쿠폰을 연결한다. 라이브당 최대 5개까지 연결할 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "추가 성공. 이번에 추가한 쿠폰만 응답한다."),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "쿠폰 목록이 비었거나 5개 초과, 요청 안에 같은 쿠폰이 중복됨(LIVE4000)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 다른 쇼핑몰의 라이브"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "이미 연결된 쿠폰(LIVE4090), 방송 대기 중이 아님(LIVE4091), "
              + "5개 초과(LIVE4098), 같은 라이브의 쿠폰 변경 처리 중(LIVE4099)")
  })
  ResponseEntity<ApiResponse<LiveCouponAddResponse>> addCoupons(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "라이브 ID") UUID liveId,
      LiveCouponAddRequest request);

  @Operation(summary = "라이브 쿠폰 삭제",
      description = "방송 대기 중(CREATED·READY)인 라이브에서 연결된 쿠폰을 뗀다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "삭제 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 다른 쇼핑몰의 라이브, 또는 라이브에 연결되지 않은 쿠폰"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 중이 아님(LIVE4091), 같은 라이브의 쿠폰 변경 처리 중(LIVE4099)")
  })
  ResponseEntity<ApiResponse<Void>> removeCoupon(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(description = "삭제할 쿠폰 ID (쇼핑몰 쿠폰 UUID)") UUID couponId);
}

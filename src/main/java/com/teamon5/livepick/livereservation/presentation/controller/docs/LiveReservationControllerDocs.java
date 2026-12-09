package com.teamon5.livepick.livereservation.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livereservation.presentation.dto.LiveReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "라이브 예약", description = "시청자 라이브 예약 API")
public interface LiveReservationControllerDocs {

  @Operation(summary = "라이브 예약",
      description = "방송 대기 중(CREATED)인 라이브를 예약한다. 로그인이 필요하다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "예약 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 필요"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 삭제됨"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "이미 예약함(LIVE4096) 또는 방송 대기 중이 아님(LIVE4097)")
  })
  ResponseEntity<ApiResponse<LiveReservationResponse>> reserve(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "라이브 ID") UUID liveId);

  @Operation(summary = "라이브 예약 취소",
      description = "방송 대기 중(CREATED, READY)인 라이브의 예약을 취소한다. 취소하면 시작 알림을 받지 않는다. "
          + "로그인이 필요하다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204",
          description = "예약 취소 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 필요"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "예약 내역이 없음(LIVE4041)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기 중이 아님(LIVE4097)")
  })
  ResponseEntity<Void> cancel(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "라이브 ID") UUID liveId);
}

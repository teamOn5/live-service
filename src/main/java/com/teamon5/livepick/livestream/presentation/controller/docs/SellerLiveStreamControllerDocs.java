package com.teamon5.livepick.livestream.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livestream.presentation.dto.SellerLiveEndResponse;
import com.teamon5.livepick.livestream.presentation.dto.SellerLivePreflightResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브 송출", description = "판매자 라이브 송출 API")
public interface SellerLiveStreamControllerDocs {

  @Operation(summary = "송출 사전 점검",
      description = "방송 시작 전에 OBS에 넣을 송출 주소(ingestUrl)와 송출 키(streamKey), "
          + "송출 연결 여부, 방송 시작 가능 여부와 막는 사유(SHOP_SUSPENDED, "
          + "BEFORE_SCHEDULED_START, INGEST_NOT_CONNECTED)를 조회한다. 판매자 미리보기 주소"
          + "(previewPlaybackUrl)는 방송 시작 전(CREATED)이면 송출 연결과 관계없이 주고, 방송 시작 "
          + "뒤에는 송출이 연결됐을 때만 준다. "
          + "송출 키를 돌려주므로 라이브 쇼핑몰의 관리자만 조회할 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "ID 형식 오류, X-User-Id 헤더 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "라이브 쇼핑몰의 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브 또는 송출 정보가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "종료·취소된 라이브")
  })
  ResponseEntity<ApiResponse<SellerLivePreflightResponse>> getPreflight(
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(description = "요청한 사용자 ID") UUID userId);

  @Operation(summary = "방송 시작",
      description = "방송 대기(CREATED) 또는 준비됨(READY) 라이브를 방송 중(RUNNING)으로 바꾼다. "
          + "시작 가능 조건은 사전 점검의 canStart와 같다: 쇼핑몰 정지가 아니고, 예정 시각이 지났고, "
          + "송출이 연결돼 있어야 한다. 조건이 맞지 않거나 상태가 맞지 않으면 409다. "
          + "쇼핑몰 관리자만 호출할 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "시작 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "ID 형식 오류, X-User-Id 헤더 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "라이브 쇼핑몰의 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브 또는 송출 정보가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "시작할 수 없는 상태이거나 시작 조건을 만족하지 않음 "
              + "(예정 시각 전, 송출 미연결, 쇼핑몰 정지)")
  })
  ResponseEntity<ApiResponse<Void>> startLive(
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(description = "요청한 사용자 ID") UUID userId);

  @Operation(summary = "방송 종료",
      description = "방송 중(RUNNING) 또는 일시 중단(PAUSED) 라이브를 판매자 종료(SELLER_ENDED)로 "
          + "종료한다. 종료 후에는 다시 시작할 수 없다. 송출자는 다음 on_update 콜백(최대 30초 뒤)에서 "
          + "409를 받아 끊긴다. 쇼핑몰 관리자만 호출할 수 있다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "종료 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "ID 형식 오류, X-User-Id 헤더 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "라이브 쇼핑몰의 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 중(RUNNING) 또는 일시 중단(PAUSED)인 라이브만 종료할 수 있음")
  })
  ResponseEntity<ApiResponse<SellerLiveEndResponse>> endLive(
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(description = "요청한 사용자 ID") UUID userId);
}

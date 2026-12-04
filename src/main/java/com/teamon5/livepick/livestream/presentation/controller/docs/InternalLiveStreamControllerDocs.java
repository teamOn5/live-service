package com.teamon5.livepick.livestream.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "내부 - 라이브 송출", description = "Nginx-RTMP 콜백·재생 인증 API (Gateway 미노출)")
public interface InternalLiveStreamControllerDocs {

  @Operation(summary = "송출 시작 콜백 (call=publish)",
      description = "Nginx-RTMP on_publish 콜백. form 본문의 name(송출 키)으로 방송을 찾는다. "
          + "종료·취소된 라이브면 거절하고, PAUSED면 RUNNING으로 되돌린다. 송출 연결됨으로 기록하고 "
          + "방송 ID 이름의 중계 주소를 Location으로 돌려준다. Nginx-RTMP는 2xx·3xx면 송출을 받고 "
          + "4xx면 끊는다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "302",
          description = "송출 허용, Location은 중계 주소"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "name 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "내부 토큰 불일치"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "송출 키 또는 라이브가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "종료·취소된 라이브, 동시에 다른 상태 전이가 일어남")
  })
  ResponseEntity<Void> authorizePublish(
      @Parameter(description = "내부 공유 토큰") String token,
      @Parameter(description = "송출 키") String streamKey);

  @Operation(summary = "송출 유지 콜백 (call=update_publish)",
      description = "Nginx-RTMP on_update 콜백(30초마다). 송출 연결 기록의 TTL(90초)을 늘린다. "
          + "종료·취소된 라이브면 409로 응답하고, Nginx-RTMP는 2xx가 아니면 송출을 끊는다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "송출 유지"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "내부 토큰 불일치"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "송출 키 또는 라이브가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "종료·취소된 라이브")
  })
  ResponseEntity<ApiResponse<Void>> keepPublish(
      @Parameter(description = "내부 공유 토큰") String token,
      @Parameter(description = "송출 키") String streamKey);

  @Operation(summary = "송출 종료 콜백 (call=publish_done)",
      description = "Nginx-RTMP on_publish_done 콜백. 송출 연결 기록을 지운다. 방송 중(RUNNING)이면 "
          + "끊김 횟수를 늘리고 PAUSED로 바꾸며, 누적 3번째 끊김이면 TERMINATED(DISCONNECTED)로 "
          + "종료한다. Nginx-RTMP는 이 응답 코드를 무시한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "처리 완료"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "내부 토큰 불일치"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "송출 키가 없음")
  })
  ResponseEntity<ApiResponse<Void>> endPublish(
      @Parameter(description = "내부 공유 토큰") String token,
      @Parameter(description = "송출 키") String streamKey);

  @Operation(summary = "판매자 미리보기 인증",
      description = "Nginx auth_request 하위 요청. X-Original-URI(/preview/hls/{liveId}...)의 "
          + "라이브 쇼핑몰 관리자인지 X-User-Id로 확인한다. Nginx는 2xx면 파일을 주고 401·403이면 "
          + "막는다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "허용"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "X-User-Id 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님, 잘못된 경로, 없는 라이브")
  })
  ResponseEntity<ApiResponse<Void>> authorizePreview(
      @Parameter(description = "Nginx가 넘긴 원래 요청 경로") String originalUri,
      @Parameter(description = "요청한 사용자 ID") UUID userId);
}

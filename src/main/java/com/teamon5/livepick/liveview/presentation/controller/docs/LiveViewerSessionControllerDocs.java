package com.teamon5.livepick.liveview.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.liveview.presentation.dto.ViewerCountResponse;
import com.teamon5.livepick.liveview.presentation.dto.ViewerEnterResponse;
import com.teamon5.livepick.liveview.presentation.dto.ViewerHeartbeatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "라이브 시청", description = "시청자 입장·하트비트·퇴장 API")
public interface LiveViewerSessionControllerDocs {

  @Operation(summary = "라이브 입장",
      description = "방송 중(RUNNING·PAUSED)인 라이브에 입장한다. 같은 기기로 다시 호출하면 "
          + "기존 세션을 돌려주고 입장을 한 번 더 기록한다. 로그인이 필요하다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "입장 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 필요"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 중인 라이브가 아님(LIVE4091)")
  })
  ResponseEntity<ApiResponse<ViewerEnterResponse>> enter(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "기기 ID (세션 구분)") String deviceId,
      @Parameter(description = "라이브 ID") UUID liveId);

  @Operation(summary = "시청 하트비트",
      description = "입장한 기기가 살아 있음을 알린다. 60초 동안 하트비트가 없으면 자동 퇴장한다. "
          + "세션이 없으면 409로 응답하므로 클라이언트는 입장을 다시 호출한다. 로그인이 필요하다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "갱신 성공, 현재 동시 접속자 수 포함"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 필요"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "세션이 없거나 방송 중인 라이브가 아님(LIVE4091)")
  })
  ResponseEntity<ApiResponse<ViewerHeartbeatResponse>> heartbeat(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "기기 ID (세션 구분)") String deviceId,
      @Parameter(description = "라이브 ID") UUID liveId);

  @Operation(summary = "라이브 퇴장",
      description = "입장한 기기를 시청자 목록에서 뺀다. 이미 퇴장했거나 입장한 적이 없어도 204다. "
          + "로그인이 필요하다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204",
          description = "퇴장 성공(이미 퇴장한 경우 포함)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
          description = "로그인 필요")
  })
  ResponseEntity<Void> leave(
      @Parameter(description = "로그인 사용자 ID (Gateway가 전달)") UUID userId,
      @Parameter(description = "기기 ID (세션 구분)") String deviceId,
      @Parameter(description = "라이브 ID") UUID liveId);

  @Operation(summary = "시청자 수 조회",
      description = "현재 동시 접속자 수와 누적 입장자 수를 돌려준다. 로그인이 필요 없고, "
          + "방송 상태와 상관없이 마지막 값을 돌려준다. 실시간 통신 전까지 화면에서 폴링용으로 쓴다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공")
  })
  ResponseEntity<ApiResponse<ViewerCountResponse>> countViewers(
      @Parameter(description = "라이브 ID") UUID liveId);
}

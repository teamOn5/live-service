package com.teamon5.livepick.livereplay.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livereplay.presentation.dto.RecordingCallbackResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "내부 - 다시보기", description = "Nginx-RTMP 녹화 콜백 API (Gateway 미노출)")
public interface InternalRecordingControllerDocs {

  @Operation(summary = "녹화 파일 완료 콜백 (call=record_done)",
      description = "Nginx-RTMP on_record_done 콜백. 스트림 키로 방송을 찾아 녹화 파일 경로를 기록하고, "
          + "다시보기가 없으면 PROCESSING으로 만든다. 같은 파일을 다시 보내도 한 번만 기록한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "접수 (변환은 비동기)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "name 또는 path 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "내부 토큰 불일치"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "스트림 키에 해당하는 라이브 없음")
  })
  ResponseEntity<ApiResponse<RecordingCallbackResponse>> recordDone(
      @Parameter(description = "내부 공유 토큰") String token,
      @Parameter(description = "스트림 이름 = 송출 키") String streamKey,
      @Parameter(description = "녹화 파일 경로") String recordingPath);
}

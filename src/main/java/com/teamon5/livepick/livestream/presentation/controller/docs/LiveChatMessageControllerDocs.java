package com.teamon5.livepick.livestream.presentation.controller.docs;

import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "라이브 채팅", description = "라이브 채팅 API")
public interface LiveChatMessageControllerDocs {

  @Operation(summary = "채팅 내역 조회",
      description = "입장 직후 이전 채팅을 불러온다. 최신 메시지부터 내려주며, before에 받은 마지막 messageId를 "
          + "넣어 다음 페이지를 받는다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "조회 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "잘못된 요청 값 (size 범위, before 형식)"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나, before 메시지가 없거나 다른 라이브의 메시지")
  })
  ResponseEntity<ApiResponse<LiveChatHistoryResponse>> getChatMessages(
      @Parameter(description = "라이브 ID") UUID liveId,
      @ParameterObject LiveChatHistoryRequest request);

}

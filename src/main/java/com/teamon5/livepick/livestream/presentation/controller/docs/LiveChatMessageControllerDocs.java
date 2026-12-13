package com.teamon5.livepick.livestream.presentation.controller.docs;

import com.msa.common.auth.AuthUser;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatHistoryResponse;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendRequest;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendResponse;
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

  @Operation(summary = "채팅 전송",
      description = "방송 중(RUNNING·PAUSED) 라이브에 채팅을 보낸다. 저장은 Redis Stream에 "
          + "모았다가 주기적으로 묶어서 하며, 저장된 메시지는 시청자 토픽에 CHAT_MESSAGE로 발송한다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201",
          description = "전송 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "내용이 비었거나 100자를 넘음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "라이브의 채팅이 꺼져 있음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없음"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "방송 대기·종료·취소 등 방송 중이 아닌 라이브")
  })
  ResponseEntity<ApiResponse<LiveChatMessageSendResponse>> sendChatMessage(
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(hidden = true) AuthUser user,
      LiveChatMessageSendRequest request);
}

package com.teamon5.livepick.live.presentation.controller.docs;

import com.msa.common.auth.AuthUser;
import com.msa.common.web.response.ApiResponse;
import com.teamon5.livepick.live.presentation.dto.SellerLiveChatSettingRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveChatSettingResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;

@Tag(name = "판매자 라이브", description = "판매자 라이브 관리 API")
public interface SellerLiveChatSettingControllerDocs {

  @Operation(summary = "라이브 채팅 활성화 변경",
      description = "방송 대기(CREATED)·방송 중(RUNNING·PAUSED) 라이브의 채팅 사용 여부를 바꾼다. "
          + "방송 중이면 시청자에게 CHAT_SETTING_CHANGED 이벤트를 바로 보낸다.")
  @ApiResponses({
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
          description = "변경 성공"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
          description = "chatEnabled 누락"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403",
          description = "쇼핑몰 관리자가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
          description = "라이브가 없거나 이 쇼핑몰의 라이브가 아님"),
      @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
          description = "종료되거나 취소된 라이브(LIVE40915), 동시에 수정되어 버전 불일치(LIVE40914)")
  })
  ResponseEntity<ApiResponse<SellerLiveChatSettingResponse>> changeChatSetting(
      @Parameter(description = "쇼핑몰 ID") UUID shopId,
      @Parameter(description = "라이브 ID") UUID liveId,
      @Parameter(hidden = true) AuthUser user,
      @Parameter(description = "채팅 사용 여부(JSON)") SellerLiveChatSettingRequest request);
}

package com.teamon5.livepick.live.presentation.controller;

import com.msa.common.auth.AuthUser;
import com.msa.common.auth.CurrentUser;
import com.msa.common.web.response.ApiResponse;
import com.msa.common.web.response.ApiResponses;
import com.teamon5.livepick.live.application.facade.LiveChatSettingFacade;
import com.teamon5.livepick.live.presentation.controller.docs.SellerLiveChatSettingControllerDocs;
import com.teamon5.livepick.live.presentation.dto.SellerLiveChatSettingRequest;
import com.teamon5.livepick.live.presentation.dto.SellerLiveChatSettingResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/seller/shops/{shopId}/lives")
@RequiredArgsConstructor
public class SellerLiveChatSettingController implements SellerLiveChatSettingControllerDocs {

  private final LiveChatSettingFacade liveChatSettingFacade;

  @Override
  @PatchMapping("/{liveId}/chat-setting")
  public ResponseEntity<ApiResponse<SellerLiveChatSettingResponse>> changeChatSetting(
      @PathVariable UUID shopId,
      @PathVariable UUID liveId,
      @CurrentUser AuthUser user,
      @Valid @RequestBody SellerLiveChatSettingRequest request) {
    return ApiResponses.ok(SellerLiveChatSettingResponse.from(
        liveChatSettingFacade.changeChatEnabled(shopId, liveId, user.accountId(),
            request.chatEnabled())));
  }
}

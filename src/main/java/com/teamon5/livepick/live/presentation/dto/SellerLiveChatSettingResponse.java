package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveChatSettingResult;
import java.util.UUID;

public record SellerLiveChatSettingResponse(UUID liveId, boolean chatEnabled) {

  public static SellerLiveChatSettingResponse from(LiveChatSettingResult result) {
    return new SellerLiveChatSettingResponse(result.liveId(), result.chatEnabled());
  }
}

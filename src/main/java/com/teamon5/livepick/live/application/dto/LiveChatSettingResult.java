package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.model.Live;
import java.util.UUID;

public record LiveChatSettingResult(
    UUID liveId,
    boolean chatEnabled) {

  public static LiveChatSettingResult from(Live live) {
    return new LiveChatSettingResult(live.getLiveUuid(), live.isChatEnabled());
  }
}

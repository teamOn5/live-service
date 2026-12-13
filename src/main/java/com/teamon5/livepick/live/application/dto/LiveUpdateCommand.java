package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import java.util.List;
import java.util.UUID;

public record LiveUpdateCommand(
    UUID shopId,
    UUID userId,
    UUID liveUuid,
    Long version,
    String title,
    String description,
    LiveCategory category,
    UUID thumbnailMediaId,
    List<String> hashtags,
    List<Host> hosts) {

  public record Host(String nickname, UUID profileMediaId) {
  }
}

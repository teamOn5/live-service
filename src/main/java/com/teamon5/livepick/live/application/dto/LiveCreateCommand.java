package com.teamon5.livepick.live.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LiveCreateCommand(
    UUID shopId,
    UUID userId,
    String title,
    String description,
    LiveCategory category,
    UUID thumbnailMediaId,
    List<Host> hosts,
    List<String> hashtags,
    LocalDateTime scheduledStartAt,
    LocalDateTime scheduledEndAt,
    List<LiveProductCommand> products,
    List<UUID> couponIds) {

  public record Host(String nickname, UUID profileMediaId) {
  }
}

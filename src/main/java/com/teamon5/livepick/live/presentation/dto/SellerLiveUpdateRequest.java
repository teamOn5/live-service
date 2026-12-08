package com.teamon5.livepick.live.presentation.dto;

import com.teamon5.livepick.live.application.dto.LiveUpdateCommand;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record SellerLiveUpdateRequest(
    @NotNull Long version,
    @Size(min = 1, max = 20) String title,
    @Size(max = 100) String description,
    LiveCategory category,
    UUID thumbnailMediaId,
    @Size(min = 1, max = 5) List<@NotNull @Valid Host> hosts,
    @Size(max = 5) List<@NotBlank @Size(max = 10) String> hashtags) {

  public record Host(@NotBlank @Size(max = 10) String nickname, UUID profileMediaId) {
  }

  public LiveUpdateCommand toCommand(UUID shopId, UUID liveId, UUID userId) {
    return new LiveUpdateCommand(shopId, userId, liveId, version, title, description, category,
        thumbnailMediaId,
        hashtags,
        hosts == null ? null : hosts.stream()
            .map(h -> new LiveUpdateCommand.Host(h.nickname(), h.profileMediaId()))
            .toList());
  }
}

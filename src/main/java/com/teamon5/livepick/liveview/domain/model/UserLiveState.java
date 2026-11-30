package com.teamon5.livepick.liveview.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserLiveState(
    UUID userUuid,
    List<UUID> reservedLiveUuids,
    List<RecentView> recentViews,
    Instant updatedAt) {

  public record RecentView(UUID liveUuid, Instant viewedAt) {}
}

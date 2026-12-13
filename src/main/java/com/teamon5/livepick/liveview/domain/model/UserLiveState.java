package com.teamon5.livepick.liveview.domain.model;

import java.time.Instant;
import java.util.UUID;

public record UserLiveState(
    UUID userUuid,
    Instant updatedAt) {}

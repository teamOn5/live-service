package com.teamon5.livepick.liveview.domain.model;

import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import java.time.Instant;
import java.util.UUID;

public record LiveAccessLog(
    String eventId,
    UUID liveUuid,
    UUID userUuid,
    String deviceId,
    UUID sessionUuid,
    AccessAction action,
    String leaveReason,
    Instant occurredAt,
    Instant createdAt) {}

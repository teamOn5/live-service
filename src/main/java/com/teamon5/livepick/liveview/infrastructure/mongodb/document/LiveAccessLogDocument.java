package com.teamon5.livepick.liveview.infrastructure.mongodb.document;

import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "live_access_logs")
public record LiveAccessLogDocument(
    @Id String eventId,
    UUID liveUuid,
    UUID userUuid,
    String deviceId,
    UUID sessionUuid,
    AccessAction action,
    String leaveReason,
    Instant occurredAt,
    Instant createdAt) {}

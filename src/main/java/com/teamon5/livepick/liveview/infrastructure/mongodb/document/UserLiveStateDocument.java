package com.teamon5.livepick.liveview.infrastructure.mongodb.document;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "user_live_states")
public record UserLiveStateDocument(@Id UUID userUuid, Instant updatedAt) {}

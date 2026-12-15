package com.teamon5.livepick.livestream.infrastructure.mongodb.document;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage.Sender;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "live_chat_messages")
public record LiveChatMessageDocument(
    @Id UUID messageUuid,
    String clientMessageId,
    UUID liveUuid,
    ChatMessageType type,
    Sender sender,
    String content,
    Instant createdAt,
    Boolean pinned) {}

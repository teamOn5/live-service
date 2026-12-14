package com.teamon5.livepick.livestream.domain.model;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import java.time.Instant;
import java.util.UUID;

public record LiveChatMessage(
    UUID messageUuid,
    String clientMessageId,
    UUID liveUuid,
    ChatMessageType type,
    Sender sender,
    String content,
    Instant createdAt,
    boolean pinned) {

  public record Sender(
      UUID userUuid, String nickname, String profileImageUrl, ChatSenderRole role) {}
}

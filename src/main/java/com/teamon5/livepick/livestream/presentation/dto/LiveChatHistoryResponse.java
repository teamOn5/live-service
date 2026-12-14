package com.teamon5.livepick.livestream.presentation.dto;

import com.teamon5.livepick.livestream.application.dto.LiveChatHistory;
import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LiveChatHistoryResponse(List<LiveChatMessageResponse> messages, boolean hasMore) {

  public static LiveChatHistoryResponse from(LiveChatHistory history) {
    return new LiveChatHistoryResponse(
        history.messages().stream().map(LiveChatMessageResponse::from).toList(),
        history.hasMore());
  }

  public record LiveChatMessageResponse(
      UUID messageId,
      ChatMessageType type,
      SenderResponse sender,
      String content,
      Instant createdAt,
      boolean pinned) {

    static LiveChatMessageResponse from(LiveChatMessage message) {
      return new LiveChatMessageResponse(message.messageUuid(), message.type(),
          SenderResponse.from(message.sender()), message.content(), message.createdAt(),
          message.pinned());
    }
  }

  public record SenderResponse(
      UUID userId,
      String nickname,
      String profileImageUrl,
      ChatSenderRole role) {

    static SenderResponse from(LiveChatMessage.Sender sender) {
      return new SenderResponse(sender.userUuid(), sender.nickname(), sender.profileImageUrl(),
          sender.role());
    }
  }
}

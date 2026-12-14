package com.teamon5.livepick.livestream.application.dto;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.UUID;

// 채팅 내역 응답과 같은 필드 이름을 써서 클라이언트가 하나의 모델로 처리하게 한다.
public record LiveChatMessageBroadcast(
    UUID messageId,
    ChatMessageType type,
    Sender sender,
    String content,
    Instant createdAt,
    boolean pinned) {

  public static LiveChatMessageBroadcast from(LiveChatMessage message) {
    return new LiveChatMessageBroadcast(message.messageUuid(), message.type(),
        new Sender(message.sender().userUuid(), message.sender().nickname(),
            message.sender().profileImageUrl(), message.sender().role()),
        message.content(), message.createdAt(), message.pinned());
  }

  public record Sender(
      UUID userId,
      String nickname,
      String profileImageUrl,
      ChatSenderRole role) {}
}

package com.teamon5.livepick.livestream.presentation.controller;

import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;
import com.teamon5.livepick.livestream.application.service.LiveChatMessageCommandService;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.infrastructure.websocket.LiveHandshakeInterceptor;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class LiveChatStompController {

  private final LiveChatMessageCommandService liveChatMessageCommandService;

  // 클라이언트는 /app/lives/{liveId}/chat-messages로 보낸다. 사용자와 역할은 핸드셰이크 때 토큰에서 정한 세션 값을 쓴다.
  @MessageMapping("/lives/{liveId}/chat-messages")
  public void send(
      @DestinationVariable UUID liveId,
      @Valid @Payload LiveChatMessageSendRequest request,
      SimpMessageHeaderAccessor accessor) {
    UUID userId = (UUID) accessor.getSessionAttributes()
        .get(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE);
    ChatSenderRole role = (ChatSenderRole) accessor.getSessionAttributes()
        .get(LiveHandshakeInterceptor.SENDER_ROLE_ATTRIBUTE);
    boolean pinned = request.pinned() && role == ChatSenderRole.SELLER;
    liveChatMessageCommandService.send(
        new LiveChatSendCommand(liveId, userId, request.content(), role, pinned));
  }
}

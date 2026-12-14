package com.teamon5.livepick.livestream.presentation.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;
import com.teamon5.livepick.livestream.application.service.LiveChatMessageCommandService;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.infrastructure.websocket.LiveHandshakeInterceptor;
import com.teamon5.livepick.livestream.presentation.dto.LiveChatMessageSendRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;

class LiveChatStompControllerTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveChatMessageCommandService commandService =
      mock(LiveChatMessageCommandService.class);
  private final LiveChatStompController controller = new LiveChatStompController(commandService);

  @Test
  void 판매자_세션이_고정을_요청하면_판매자_역할로_고정해서_보낸다() {
    sendAs(ChatSenderRole.SELLER, new LiveChatMessageSendRequest("공지입니다", true));

    LiveChatSendCommand command = capturedCommand();
    assertThat(command.role()).isEqualTo(ChatSenderRole.SELLER);
    assertThat(command.pinned()).isTrue();
    assertThat(command.userId()).isEqualTo(USER_ID);
    assertThat(command.liveUuid()).isEqualTo(LIVE_ID);
  }

  @Test
  void 시청자_세션이_고정을_요청해도_고정하지_않는다() {
    sendAs(ChatSenderRole.VIEWER, new LiveChatMessageSendRequest("고정 시도", true));

    LiveChatSendCommand command = capturedCommand();
    assertThat(command.role()).isEqualTo(ChatSenderRole.VIEWER);
    assertThat(command.pinned()).isFalse();
  }

  private void sendAs(ChatSenderRole role, LiveChatMessageSendRequest request) {
    Map<String, Object> sessionAttributes = new HashMap<>();
    sessionAttributes.put(LiveHandshakeInterceptor.USER_ID_ATTRIBUTE, USER_ID);
    sessionAttributes.put(LiveHandshakeInterceptor.SENDER_ROLE_ATTRIBUTE, role);
    SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.create();
    accessor.setSessionAttributes(sessionAttributes);
    controller.send(LIVE_ID, request, accessor);
  }

  private LiveChatSendCommand capturedCommand() {
    ArgumentCaptor<LiveChatSendCommand> captor = ArgumentCaptor.forClass(LiveChatSendCommand.class);
    verify(commandService).send(captor.capture());
    return captor.getValue();
  }
}

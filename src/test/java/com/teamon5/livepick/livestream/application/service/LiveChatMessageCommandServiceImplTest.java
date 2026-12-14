package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.livestream.application.client.LiveChatMessageBuffer;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.application.dto.LiveChatReceipt;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveChatMessageCommandServiceImplTest {

  private final UUID liveUuid = UUID.randomUUID();
  private final UUID userId = UUID.randomUUID();
  private final LiveQueryService liveQueryService = org.mockito.Mockito.mock(
      LiveQueryService.class);
  private final LiveChatMessageBuffer buffer = org.mockito.Mockito.mock(
      LiveChatMessageBuffer.class);
  private final LiveRealtimePublisher publisher = org.mockito.Mockito.mock(
      LiveRealtimePublisher.class);
  private LiveChatMessageCommandService service;

  @BeforeEach
  void setUp() {
    service = new LiveChatMessageCommandServiceImpl(liveQueryService, buffer, publisher);
    given(liveQueryService.getStatus(liveUuid)).willReturn(LiveStatus.RUNNING);
    given(liveQueryService.isChatEnabled(liveUuid)).willReturn(true);
  }

  @Test
  void 방송_중이고_채팅이_켜져_있으면_버퍼에_넣고_시청자에게_발송한다() {
    LiveChatReceipt receipt = service.send(new LiveChatSendCommand(liveUuid, userId, "안녕하세요", ChatSenderRole.VIEWER, false));

    ArgumentCaptor<LiveChatMessage> saved = ArgumentCaptor.forClass(LiveChatMessage.class);
    verify(buffer).append(saved.capture());
    assertThat(saved.getValue().messageUuid()).isEqualTo(receipt.messageId());
    assertThat(saved.getValue().content()).isEqualTo("안녕하세요");
    verify(publisher).publish(eq(liveUuid), eq(LiveRealtimeAudience.VIEWERS),
        eq("CHAT_MESSAGE"), any());
  }

  @Test
  void 방송_중이_아니면_버퍼에_넣지_않고_409를_던진다() {
    given(liveQueryService.getStatus(liveUuid)).willReturn(LiveStatus.CREATED);

    assertThatThrownBy(() -> service.send(new LiveChatSendCommand(liveUuid, userId, "안녕하세요", ChatSenderRole.VIEWER, false)))
        .isInstanceOf(BusinessException.class)
        .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
            .isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION));
    verifyNoInteractions(buffer, publisher);
  }

  @Test
  void 채팅이_꺼져_있으면_403을_던지고_버퍼에_넣지_않는다() {
    given(liveQueryService.isChatEnabled(liveUuid)).willReturn(false);

    assertThatThrownBy(() -> service.send(new LiveChatSendCommand(liveUuid, userId, "안녕하세요", ChatSenderRole.VIEWER, false)))
        .isInstanceOf(BusinessException.class)
        .satisfies(e -> assertThat(((BusinessException) e).getErrorCode())
            .isEqualTo(LiveStreamErrorCode.CHAT_DISABLED));
    verifyNoInteractions(buffer, publisher);
  }

  @Test
  void 버퍼_저장이_실패하면_발송하지_않는다() {
    doThrow(new IllegalStateException("redis down")).when(buffer).append(any());

    assertThatThrownBy(() -> service.send(new LiveChatSendCommand(liveUuid, userId, "안녕하세요", ChatSenderRole.VIEWER, false)))
        .isInstanceOf(IllegalStateException.class);
    verify(publisher, never()).publish(any(), any(), any(), any());
  }
}

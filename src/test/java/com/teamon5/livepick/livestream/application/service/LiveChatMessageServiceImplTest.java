package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.livestream.application.dto.LiveChatHistory;
import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage.Sender;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LiveChatMessageServiceImplTest {

  private final UUID liveUuid = UUID.randomUUID();
  private final LiveChatMessageRepository repository = mock(LiveChatMessageRepository.class);
  private final LiveQueryService liveQueryService = mock(LiveQueryService.class);
  private LiveChatMessageServiceImpl service;

  @BeforeEach
  void setUp() {
    service = new LiveChatMessageServiceImpl(repository, liveQueryService);
  }

  @Test
  void 요청한_개수보다_한_개_많이_조회한다() {
    given(repository.findHistory(any(), any(), anyInt())).willReturn(List.of());

    service.getHistory(liveUuid, null, 50);

    then(repository).should().findHistory(eq(liveUuid), any(), eq(51));
  }

  @Test
  void 요청한_개수보다_많으면_hasMore가_참이고_개수만큼만_응답한다() {
    List<LiveChatMessage> found = List.of(message(liveUuid), message(liveUuid),
        message(liveUuid));
    given(repository.findHistory(any(), any(), anyInt())).willReturn(found);

    LiveChatHistory history = service.getHistory(liveUuid, null, 2);

    assertThat(history.hasMore()).isTrue();
    assertThat(history.messages()).containsExactly(found.get(0), found.get(1));
  }

  @Test
  void 요청한_개수_이하면_hasMore가_거짓이다() {
    List<LiveChatMessage> found = List.of(message(liveUuid));
    given(repository.findHistory(any(), any(), anyInt())).willReturn(found);

    LiveChatHistory history = service.getHistory(liveUuid, null, 2);

    assertThat(history.hasMore()).isFalse();
    assertThat(history.messages()).containsExactly(found.get(0));
  }

  @Test
  void before_메시지가_없으면_404로_응답한다() {
    UUID beforeMessageUuid = UUID.randomUUID();
    given(repository.findByMessageUuid(beforeMessageUuid)).willReturn(Optional.empty());

    assertThatThrownBy(() -> service.getHistory(liveUuid, beforeMessageUuid, 50))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveStreamErrorCode.CHAT_MESSAGE_NOT_FOUND);
  }

  @Test
  void before_메시지가_다른_라이브의_것이면_404로_응답한다() {
    LiveChatMessage otherLiveMessage = message(UUID.randomUUID());
    given(repository.findByMessageUuid(otherLiveMessage.messageUuid()))
        .willReturn(Optional.of(otherLiveMessage));

    assertThatThrownBy(() ->
        service.getHistory(liveUuid, otherLiveMessage.messageUuid(), 50))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveStreamErrorCode.CHAT_MESSAGE_NOT_FOUND);
  }

  private LiveChatMessage message(UUID targetLiveUuid) {
    return new LiveChatMessage(UUID.randomUUID(), null, targetLiveUuid, ChatMessageType.TEXT,
        new Sender(UUID.randomUUID(), "노글리", null, ChatSenderRole.VIEWER), "안녕하세요",
        Instant.parse("2026-12-01T11:12:03Z"), false);
  }
}

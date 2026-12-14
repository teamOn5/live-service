package com.teamon5.livepick.livestream.infrastructure.redis;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveChatMessageStreamTest {

  @Test
  void 메시지를_필드로_바꾸고_다시_읽어도_같은_메시지가_된다() {
    LiveChatMessage message = new LiveChatMessage(UUID.randomUUID(), null, UUID.randomUUID(),
        ChatMessageType.TEXT,
        new LiveChatMessage.Sender(UUID.randomUUID(), null, null, ChatSenderRole.VIEWER),
        "안녕하세요", Instant.parse("2026-12-01T11:12:03Z"), true);

    LiveChatMessage restored = LiveChatMessageStream.fromFields(
        LiveChatMessageStream.toFields(message));

    assertThat(restored.messageUuid()).isEqualTo(message.messageUuid());
    assertThat(restored.liveUuid()).isEqualTo(message.liveUuid());
    assertThat(restored.type()).isEqualTo(ChatMessageType.TEXT);
    assertThat(restored.sender().userUuid()).isEqualTo(message.sender().userUuid());
    assertThat(restored.sender().role()).isEqualTo(ChatSenderRole.VIEWER);
    assertThat(restored.content()).isEqualTo("안녕하세요");
    assertThat(restored.createdAt()).isEqualTo(message.createdAt());
  }

  @Test
  void 필드_값에_null이_들어가지_않는다() {
    LiveChatMessage message = new LiveChatMessage(UUID.randomUUID(), null, UUID.randomUUID(),
        ChatMessageType.TEXT,
        new LiveChatMessage.Sender(UUID.randomUUID(), null, null, ChatSenderRole.VIEWER),
        "안녕하세요", Instant.now(), false);

    Map<String, String> fields = LiveChatMessageStream.toFields(message);

    assertThat(fields.values()).doesNotContainNull();
  }
}

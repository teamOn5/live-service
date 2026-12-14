package com.teamon5.livepick.livestream.infrastructure.mongodb.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage.Sender;
import com.teamon5.livepick.livestream.infrastructure.mongodb.document.LiveChatMessageDocument;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveChatMessageDocumentMapperTest {

  private final LiveChatMessage message = new LiveChatMessage(UUID.randomUUID(), "c-7d1e",
      UUID.randomUUID(), ChatMessageType.TEXT,
      new Sender(UUID.randomUUID(), "노글리", null, ChatSenderRole.VIEWER),
      "M 사이즈 어깨너비 얼마예요?", Instant.parse("2026-12-01T11:12:03Z"), false);

  @Test
  void 채팅_메시지를_Document로_변환하면_모든_필드가_옮겨진다() {
    LiveChatMessageDocument document = LiveChatMessageDocumentMapper.toDocument(message);

    assertThat(document.messageUuid()).isEqualTo(message.messageUuid());
    assertThat(document.clientMessageId()).isEqualTo("c-7d1e");
    assertThat(document.liveUuid()).isEqualTo(message.liveUuid());
    assertThat(document.sender()).isEqualTo(message.sender());
    assertThat(document.content()).isEqualTo(message.content());
  }

  @Test
  void Document를_도메인으로_복원하면_원래_메시지와_같다() {
    LiveChatMessage restored = LiveChatMessageDocumentMapper.toDomain(
        LiveChatMessageDocumentMapper.toDocument(message));

    assertThat(restored).isEqualTo(message);
  }
}

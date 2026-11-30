package com.teamon5.livepick.livestream.infrastructure;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;

final class LiveChatMessageDocumentMapper {

  private LiveChatMessageDocumentMapper() {
  }

  static LiveChatMessageDocument toDocument(LiveChatMessage m) {
    return new LiveChatMessageDocument(m.messageUuid(), m.clientMessageId(), m.liveUuid(),
        m.type(), m.sender(), m.content(), m.createdAt());
  }

  static LiveChatMessage toDomain(LiveChatMessageDocument d) {
    return new LiveChatMessage(d.messageUuid(), d.clientMessageId(), d.liveUuid(), d.type(),
        d.sender(), d.content(), d.createdAt());
  }
}

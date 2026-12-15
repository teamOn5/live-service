package com.teamon5.livepick.livestream.infrastructure.mongodb.mapper;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.infrastructure.mongodb.document.LiveChatMessageDocument;

public final class LiveChatMessageDocumentMapper {

  private LiveChatMessageDocumentMapper() {
  }

  public static LiveChatMessageDocument toDocument(LiveChatMessage m) {
    return new LiveChatMessageDocument(m.messageUuid(), m.clientMessageId(), m.liveUuid(),
        m.type(), m.sender(), m.content(), m.createdAt(), m.pinned());
  }

  public static LiveChatMessage toDomain(LiveChatMessageDocument d) {
    return new LiveChatMessage(d.messageUuid(), d.clientMessageId(), d.liveUuid(), d.type(),
        d.sender(), d.content(), d.createdAt(), Boolean.TRUE.equals(d.pinned()));
  }
}

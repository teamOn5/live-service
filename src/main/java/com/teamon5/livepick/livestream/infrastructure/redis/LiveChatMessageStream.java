package com.teamon5.livepick.livestream.infrastructure.redis;

import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// 채팅 저장 버퍼(Redis Stream)의 키와 필드 형식을 한곳에서 관리한다.
public final class LiveChatMessageStream {

  public static final String KEY = "live:chat:messages";
  public static final String GROUP = "live-chat-saver";
  public static final String CONSUMER = "saver";

  private static final String MESSAGE_ID = "messageId";
  private static final String LIVE_ID = "liveId";
  private static final String TYPE = "type";
  private static final String USER_ID = "userId";
  private static final String ROLE = "role";
  private static final String CONTENT = "content";
  private static final String CREATED_AT = "createdAt";
  private static final String PINNED = "pinned";

  private LiveChatMessageStream() {
  }

  public static Map<String, String> toFields(LiveChatMessage message) {
    Map<String, String> fields = new HashMap<>();
    fields.put(MESSAGE_ID, message.messageUuid().toString());
    fields.put(LIVE_ID, message.liveUuid().toString());
    fields.put(TYPE, message.type().name());
    fields.put(USER_ID, message.sender().userUuid().toString());
    fields.put(ROLE, message.sender().role().name());
    fields.put(CONTENT, message.content());
    fields.put(CREATED_AT, message.createdAt().toString());
    fields.put(PINNED, String.valueOf(message.pinned()));
    return fields;
  }

  public static LiveChatMessage fromFields(Map<?, ?> fields) {
    return new LiveChatMessage(
        UUID.fromString(value(fields, MESSAGE_ID)),
        null,
        UUID.fromString(value(fields, LIVE_ID)),
        ChatMessageType.valueOf(value(fields, TYPE)),
        new LiveChatMessage.Sender(
            UUID.fromString(value(fields, USER_ID)),
            null,
            null,
            ChatSenderRole.valueOf(value(fields, ROLE))),
        value(fields, CONTENT),
        Instant.parse(value(fields, CREATED_AT)),
        Boolean.parseBoolean(value(fields, PINNED)));
  }

  private static String value(Map<?, ?> fields, String name) {
    return String.valueOf(fields.get(name));
  }
}

package com.teamon5.livepick.livestream.infrastructure.batch;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import com.teamon5.livepick.livestream.infrastructure.redis.LiveChatMessageStream;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Redis Stream에 쌓인 채팅을 주기적으로 묶어서 저장한다. 저장에 실패한 항목은 ACK하지 않아 다음 주기에 다시 읽는다.
// 같은 messageId는 Mongo save가 덮어쓰므로 재시도로 중복 저장되지 않는다.
@Slf4j
@Component
@ConditionalOnProperty(name = "live.chat.batch.enabled", havingValue = "true",
    matchIfMissing = true)
@RequiredArgsConstructor
public class LiveChatMessageBatchSaver {

  static final int BATCH_SIZE = 500;
  private static final String BUSY_GROUP = "BUSYGROUP";

  private final StringRedisTemplate redisTemplate;
  private final LiveChatMessageRepository liveChatMessageRepository;
  private boolean groupReady;

  @Scheduled(fixedDelayString = "${live.chat.batch.interval-ms:1000}")
  public void flush() {
    ensureGroup();
    List<MapRecord<String, Object, Object>> records = readPendingOrNew();
    if (records.isEmpty()) {
      return;
    }
    List<LiveChatMessage> messages = records.stream()
        .map(record -> LiveChatMessageStream.fromFields(record.getValue()))
        .toList();
    try {
      liveChatMessageRepository.saveAll(messages);
    } catch (RuntimeException failure) {
      log.warn("채팅 배치 저장에 실패했습니다. 다음 주기에 다시 저장합니다. count={}", messages.size(),
          failure);
      return;
    }
    RecordId[] ids = records.stream().map(MapRecord::getId).toArray(RecordId[]::new);
    redisTemplate.opsForStream().acknowledge(LiveChatMessageStream.KEY,
        LiveChatMessageStream.GROUP, ids);
  }

  // 이전에 읽고 ACK하지 못한 항목을 먼저 처리하고, 없으면 새 항목을 읽는다.
  private List<MapRecord<String, Object, Object>> readPendingOrNew() {
    Consumer consumer = Consumer.from(LiveChatMessageStream.GROUP, LiveChatMessageStream.CONSUMER);
    StreamReadOptions options = StreamReadOptions.empty().count(BATCH_SIZE);
    List<MapRecord<String, Object, Object>> pending = redisTemplate.opsForStream().read(consumer,
        options, StreamOffset.create(LiveChatMessageStream.KEY, ReadOffset.from("0")));
    if (pending != null && !pending.isEmpty()) {
      return pending;
    }
    List<MapRecord<String, Object, Object>> fresh = redisTemplate.opsForStream().read(consumer,
        options, StreamOffset.create(LiveChatMessageStream.KEY, ReadOffset.lastConsumed()));
    return fresh == null ? List.of() : fresh;
  }

  private void ensureGroup() {
    if (groupReady) {
      return;
    }
    try {
      redisTemplate.opsForStream().createGroup(LiveChatMessageStream.KEY, ReadOffset.from("0"),
          LiveChatMessageStream.GROUP);
    } catch (RedisSystemException failure) {
      if (!isBusyGroup(failure)) {
        throw failure;
      }
    }
    groupReady = true;
  }

  private boolean isBusyGroup(Throwable failure) {
    for (Throwable current = failure; current != null; current = current.getCause()) {
      if (current.getMessage() != null && current.getMessage().contains(BUSY_GROUP)) {
        return true;
      }
    }
    return false;
  }
}

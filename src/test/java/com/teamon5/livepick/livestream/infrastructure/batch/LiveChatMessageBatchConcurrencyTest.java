package com.teamon5.livepick.livestream.infrastructure.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import com.teamon5.livepick.livestream.application.client.LiveChatMessageBuffer;
import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import com.teamon5.livepick.livestream.infrastructure.redis.LiveChatMessageBufferImpl;
import com.teamon5.livepick.livestream.infrastructure.redis.LiveChatMessageStream;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
class LiveChatMessageBatchConcurrencyTest {

  private static final int SENDER_COUNT = 40;

  @Container
  static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4"))
      .withExposedPorts(6379);

  private final LiveChatMessageRepository repository = mock(LiveChatMessageRepository.class);
  private final Set<UUID> savedIds = ConcurrentHashMap.newKeySet();
  private LettuceConnectionFactory connectionFactory;
  private LiveChatMessageBuffer buffer;
  private LiveChatMessageBatchSaver saver;

  @BeforeEach
  void setUp() {
    connectionFactory = new LettuceConnectionFactory(
        new RedisStandaloneConfiguration(redis.getHost(), redis.getMappedPort(6379)));
    connectionFactory.afterPropertiesSet();
    connectionFactory.start();
    StringRedisTemplate redisTemplate = new StringRedisTemplate(connectionFactory);
    redisTemplate.delete(LiveChatMessageStream.KEY);
    buffer = new LiveChatMessageBufferImpl(redisTemplate);
    saver = new LiveChatMessageBatchSaver(redisTemplate, repository);
    doAnswer(invocation -> {
      List<LiveChatMessage> messages = invocation.getArgument(0);
      messages.forEach(message -> savedIds.add(message.messageUuid()));
      return null;
    }).when(repository).saveAll(anyList());
  }

  @AfterEach
  void tearDown() {
    connectionFactory.destroy();
  }

  @Test
  void 여러_사용자가_동시에_보낸_메시지는_모두_정확히_한_번씩_저장된다() throws Exception {
    List<UUID> sentIds = sendConcurrently();

    saver.flush();

    assertThat(sentIds).hasSize(SENDER_COUNT).doesNotHaveDuplicates();
    assertThat(savedIds).containsExactlyInAnyOrderElementsOf(sentIds);
  }

  private List<UUID> sendConcurrently() throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(SENDER_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    try {
      List<Future<UUID>> futures = IntStream.range(0, SENDER_COUNT)
          .mapToObj(i -> executor.submit(() -> {
            start.await();
            UUID messageId = UUID.randomUUID();
            buffer.append(new LiveChatMessage(messageId, null, UUID.randomUUID(),
                ChatMessageType.TEXT,
                new LiveChatMessage.Sender(UUID.randomUUID(), null, null,
                    ChatSenderRole.VIEWER),
                "동시 전송", Instant.now(), false));
            return messageId;
          }))
          .collect(Collectors.toList());
      start.countDown();
      return futures.stream().map(future -> get(future)).toList();
    } finally {
      executor.shutdownNow();
    }
  }

  private static UUID get(Future<UUID> future) {
    try {
      return future.get(10, TimeUnit.SECONDS);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}

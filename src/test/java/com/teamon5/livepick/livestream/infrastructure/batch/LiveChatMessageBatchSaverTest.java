package com.teamon5.livepick.livestream.infrastructure.batch;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.livestream.application.client.LiveChatMessageBuffer;
import com.teamon5.livepick.livestream.domain.enums.ChatMessageType;
import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import com.teamon5.livepick.livestream.domain.repository.LiveChatMessageRepository;
import com.teamon5.livepick.livestream.infrastructure.redis.LiveChatMessageBufferImpl;
import com.teamon5.livepick.livestream.infrastructure.redis.LiveChatMessageStream;
import java.time.Instant;
import java.util.UUID;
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
class LiveChatMessageBatchSaverTest {

  @Container
  static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4"))
      .withExposedPorts(6379);

  private final LiveChatMessageRepository repository = mock(LiveChatMessageRepository.class);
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
  }

  @AfterEach
  void tearDown() {
    connectionFactory.destroy();
  }

  @Test
  void 버퍼에_쌓인_메시지를_한_번에_저장하고_확인한_뒤에는_다시_저장하지_않는다() {
    buffer.append(message("첫 번째"));
    buffer.append(message("두 번째"));

    saver.flush();
    saver.flush();

    verify(repository, times(1)).saveAll(anyList());
  }

  @Test
  void 저장에_실패하면_확인하지_않은_메시지를_다음_주기에_다시_저장한다() {
    buffer.append(message("재시도 대상"));
    doThrow(new IllegalStateException("mongo down"))
        .doNothing()
        .when(repository).saveAll(anyList());

    saver.flush();
    saver.flush();

    verify(repository, times(2)).saveAll(anyList());
  }

  private static LiveChatMessage message(String content) {
    return new LiveChatMessage(UUID.randomUUID(), null, UUID.randomUUID(),
        ChatMessageType.TEXT,
        new LiveChatMessage.Sender(UUID.randomUUID(), null, null, ChatSenderRole.VIEWER),
        content, Instant.now(), false);
  }
}

package com.teamon5.livepick.livestream.infrastructure.websocket;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

// 리스너는 시작할 때 Redis에 구독하므로, Redis가 없는 테스트 프로필에서는 끈다.
@Configuration
@ConditionalOnProperty(name = "live.realtime.relay.enabled", havingValue = "true",
    matchIfMissing = true)
public class LiveRealtimeRelayConfig {

  @Bean
  RedisMessageListenerContainer liveRealtimeListenerContainer(
      RedisConnectionFactory connectionFactory,
      LiveRealtimeRelay liveRealtimeRelay) {
    RedisMessageListenerContainer container = new RedisMessageListenerContainer();
    container.setConnectionFactory(connectionFactory);
    // 기본 실행기는 여러 스레드가 메시지를 처리해 seq 순서가 뒤집힐 수 있다. 단일 스레드로 순서를 지킨다.
    container.setTaskExecutor(singleThreadRelayExecutor());
    container.addMessageListener(
        liveRealtimeRelay, new PatternTopic(LiveTopics.ALL_LIVES_PATTERN));
    return container;
  }

  private static ExecutorService singleThreadRelayExecutor() {
    return Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, "live-realtime-relay");
      thread.setDaemon(true);
      return thread;
    });
  }
}

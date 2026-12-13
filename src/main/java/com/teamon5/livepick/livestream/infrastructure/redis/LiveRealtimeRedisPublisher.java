package com.teamon5.livepick.livestream.infrastructure.redis;

import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import com.teamon5.livepick.livestream.infrastructure.websocket.LiveTopics;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class LiveRealtimeRedisPublisher implements LiveRealtimePublisher {

  private final StringRedisTemplate redisTemplate;
  private final ObjectMapper objectMapper;

  // seq는 INCR로 원자적으로 올려서 인스턴스가 여러 대여도 라이브마다 번호가 겹치지 않는다.
  @Override
  public void publish(
      UUID liveUuid, LiveRealtimeAudience audience, String type, Object payload) {
    long seq = redisTemplate.opsForValue().increment(seqKey(liveUuid), 1L);
    String body = objectMapper.writeValueAsString(Map.of(
        "type", type,
        "live_id", liveUuid.toString(),
        "seq", seq,
        "occurred_at", Instant.now().toString(),
        "payload", payload));
    redisTemplate.convertAndSend(destination(liveUuid, audience), body);
  }

  private static String seqKey(UUID liveUuid) {
    return "live:" + liveUuid + ":seq";
  }

  private static String destination(UUID liveUuid, LiveRealtimeAudience audience) {
    return audience == LiveRealtimeAudience.SELLER
        ? LiveTopics.seller(liveUuid)
        : LiveTopics.viewers(liveUuid);
  }
}

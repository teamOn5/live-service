package com.teamon5.livepick.livestream.infrastructure.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import com.teamon5.livepick.livestream.infrastructure.websocket.LiveTopics;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;

class LiveRealtimeRedisPublisherTest {

  private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
  @SuppressWarnings("unchecked")
  private final ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
  private final LiveRealtimeRedisPublisher publisher =
      new LiveRealtimeRedisPublisher(redisTemplate, new ObjectMapper());

  @Test
  void 시청자_이벤트는_시청자_토픽으로_보낸다() {
    UUID liveUuid = UUID.randomUUID();
    stubSeq(liveUuid, 1L);

    publisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, "TEST", "hello");

    verify(redisTemplate).convertAndSend(eq(LiveTopics.viewers(liveUuid)), anyString());
  }

  @Test
  void 판매자_이벤트는_판매자_토픽으로_보낸다() {
    UUID liveUuid = UUID.randomUUID();
    stubSeq(liveUuid, 1L);

    publisher.publish(liveUuid, LiveRealtimeAudience.SELLER, "TEST", "hello");

    verify(redisTemplate).convertAndSend(eq(LiveTopics.seller(liveUuid)), anyString());
  }

  @Test
  void 같은_라이브의_이벤트는_INCR_번호를_seq로_담는다() {
    UUID liveUuid = UUID.randomUUID();
    stubSeq(liveUuid, 42L);

    publisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, "TEST", "hello");

    ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
    verify(redisTemplate).convertAndSend(anyString(), body.capture());
    assertThat(body.getValue()).contains("\"seq\":42");
    assertThat(body.getValue()).contains("\"type\":\"TEST\"");
    assertThat(body.getValue()).contains("\"live_id\":\"" + liveUuid + "\"");
  }

  private void stubSeq(UUID liveUuid, long seq) {
    when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    when(valueOperations.increment("live:" + liveUuid + ":seq", 1L)).thenReturn(seq);
  }
}

package com.teamon5.livepick.livestream.infrastructure.redis;

import com.teamon5.livepick.livestream.application.client.LiveChatMessageBuffer;
import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveChatMessageBufferImpl implements LiveChatMessageBuffer {

  private final StringRedisTemplate redisTemplate;

  @Override
  public void append(LiveChatMessage message) {
    redisTemplate.opsForStream().add(LiveChatMessageStream.KEY,
        LiveChatMessageStream.toFields(message));
  }
}

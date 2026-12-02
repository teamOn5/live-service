package com.teamon5.livepick.live.infrastructure.redis;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.client.LiveCreateLock;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveCreateLockImpl implements LiveCreateLock {

  private static final String KEY_PREFIX = "live:create-lock:shop:";
  private static final Duration TTL = Duration.ofSeconds(10);
  private static final RedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
      "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) "
          + "else return 0 end", Long.class);

  private final StringRedisTemplate redisTemplate;

  @Override
  public <T> T execute(UUID shopId, Supplier<T> action) {
    String key = KEY_PREFIX + shopId;
    String token = UUID.randomUUID().toString();
    acquire(key, token);
    try {
      return action.get();
    } finally {
      release(key, token);
    }
  }

  private void acquire(String key, String token) {
    Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, token, TTL);
    if (!Boolean.TRUE.equals(acquired)) {
      throw new BusinessException(LiveErrorCode.LIVE_CREATE_IN_PROGRESS);
    }
  }

  // TTL이 지나 다른 요청이 새로 잡은 락을 지우지 않도록 내 토큰일 때만 지운다.
  private void release(String key, String token) {
    redisTemplate.execute(RELEASE_SCRIPT, List.of(key), token);
  }
}

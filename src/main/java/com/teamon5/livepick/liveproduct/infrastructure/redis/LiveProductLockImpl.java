package com.teamon5.livepick.liveproduct.infrastructure.redis;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.liveproduct.application.client.LiveProductLock;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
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
public class LiveProductLockImpl implements LiveProductLock {

  private static final String KEY_PREFIX = "live:product-lock:live:";
  private static final Duration TTL = Duration.ofSeconds(10);
  private static final RedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
      "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) "
          + "else return 0 end", Long.class);

  private final StringRedisTemplate redisTemplate;

  @Override
  public <T> T execute(UUID liveUuid, Supplier<T> action) {
    String key = KEY_PREFIX + liveUuid;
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
      throw new BusinessException(LiveProductErrorCode.LIVE_PRODUCT_UPDATE_IN_PROGRESS);
    }
  }

  // TTL이 지나 다른 요청이 새로 잡은 락을 지우지 않도록 내 토큰일 때만 지운다.
  private void release(String key, String token) {
    redisTemplate.execute(RELEASE_SCRIPT, List.of(key), token);
  }
}

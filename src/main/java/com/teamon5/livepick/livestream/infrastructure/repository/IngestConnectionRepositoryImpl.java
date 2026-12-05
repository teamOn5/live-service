package com.teamon5.livepick.livestream.infrastructure.repository;

import com.teamon5.livepick.livestream.domain.repository.IngestConnectionRepository;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IngestConnectionRepositoryImpl implements IngestConnectionRepository {

  private static final String CONNECTED_KEY_PREFIX = "live:stream:ingest-connected:";
  private static final String DISCONNECT_COUNT_KEY_PREFIX = "live:stream:disconnect-count:";
  private static final String CHECKED_KEY_PREFIX = "live:stream:ingest-checked:";
  private static final String CONNECTED = "1";
  // Nginx-RTMP on_update가 30초마다 갱신한다. 콜백이 한두 번 늦어도 끊긴 것으로 보지 않도록 3배로 둔다.
  private static final Duration CONNECTED_TTL = Duration.ofSeconds(90);
  private static final Duration DISCONNECT_COUNT_TTL = Duration.ofHours(24);
  // 점검 완료는 송출이 이어지는 동안 on_update로 갱신한다. 끊긴 뒤 10분이 지나면 다시 점검해야 한다.
  private static final Duration CHECKED_TTL = Duration.ofMinutes(10);

  private final StringRedisTemplate redisTemplate;

  @Override
  public void connect(UUID liveUuid) {
    redisTemplate.opsForValue().set(CONNECTED_KEY_PREFIX + liveUuid, CONNECTED, CONNECTED_TTL);
  }

  @Override
  public void disconnect(UUID liveUuid) {
    redisTemplate.delete(CONNECTED_KEY_PREFIX + liveUuid);
  }

  @Override
  public boolean isConnected(UUID liveUuid) {
    return Boolean.TRUE.equals(redisTemplate.hasKey(CONNECTED_KEY_PREFIX + liveUuid));
  }

  @Override
  public long increaseDisconnectCount(UUID liveUuid) {
    String key = DISCONNECT_COUNT_KEY_PREFIX + liveUuid;
    Long count = redisTemplate.opsForValue().increment(key);
    redisTemplate.expire(key, DISCONNECT_COUNT_TTL);
    return count == null ? 0 : count;
  }

  @Override
  public void markChecked(UUID liveUuid) {
    redisTemplate.opsForValue().set(CHECKED_KEY_PREFIX + liveUuid, CONNECTED, CHECKED_TTL);
  }

  @Override
  public boolean isChecked(UUID liveUuid) {
    return Boolean.TRUE.equals(redisTemplate.hasKey(CHECKED_KEY_PREFIX + liveUuid));
  }
}

package com.teamon5.livepick.liveview.infrastructure.repository;

import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ViewerSessionRepositoryImpl implements ViewerSessionRepository {

  private static final String SESSION_KEY_PREFIX = "live:viewer:session:";
  private static final String VIEWERS_KEY_PREFIX = "live:viewers:";
  private static final String VISITORS_KEY_PREFIX = "live:visitors:";

  private final StringRedisTemplate redisTemplate;

  // setIfAbsent는 키가 없을 때만 원자적으로 저장하므로, 같은 기기의 동시 입장도 한 번만 등록된다.
  @Override
  public UUID registerOrGet(UUID liveUuid, String deviceId, UUID sessionId) {
    String sessionKey = SESSION_KEY_PREFIX + liveUuid + ":" + deviceId;
    Boolean registered =
        redisTemplate.opsForValue().setIfAbsent(sessionKey, sessionId.toString());
    if (Boolean.TRUE.equals(registered)) {
      redisTemplate.opsForZSet().add(VIEWERS_KEY_PREFIX + liveUuid, deviceId,
          System.currentTimeMillis());
      return sessionId;
    }
    return UUID.fromString(redisTemplate.opsForValue().get(sessionKey));
  }

  // 누적 입장자는 회원 ID 기준 Set이라 같은 회원이 여러 번 들어와도 한 번만 센다.
  @Override
  public void addVisitor(UUID liveUuid, UUID userId) {
    redisTemplate.opsForSet().add(VISITORS_KEY_PREFIX + liveUuid, userId.toString());
  }

  @Override
  public long countViewers(UUID liveUuid) {
    Long count = redisTemplate.opsForZSet().zCard(VIEWERS_KEY_PREFIX + liveUuid);
    return count == null ? 0 : count;
  }

  @Override
  public long countVisitors(UUID liveUuid) {
    Long count = redisTemplate.opsForSet().size(VISITORS_KEY_PREFIX + liveUuid);
    return count == null ? 0 : count;
  }
}

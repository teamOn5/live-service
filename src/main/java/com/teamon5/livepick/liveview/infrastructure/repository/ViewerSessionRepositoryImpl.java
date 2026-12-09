package com.teamon5.livepick.liveview.infrastructure.repository;

import com.teamon5.livepick.liveview.domain.model.StaleViewer;
import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ViewerSessionRepositoryImpl implements ViewerSessionRepository {

  private static final String SESSION_KEY_PREFIX = "live:viewer:session:";
  private static final String VIEWERS_KEY_PREFIX = "live:viewers:";
  private static final String VISITORS_KEY_PREFIX = "live:visitors:";
  private static final String CURRENT_LIVE_KEY_PREFIX = "live:viewer:current:";
  private static final String ACTIVE_LIVES_KEY = "live:viewer:active-lives";

  private final StringRedisTemplate redisTemplate;

  // setIfAbsent는 키가 없을 때만 원자적으로 저장하므로, 같은 회원·기기의 동시 입장도 한 번만 등록된다.
  @Override
  public UUID registerOrGet(UUID liveUuid, UUID userId, String deviceId, UUID sessionId) {
    String member = member(userId, deviceId);
    String sessionKey = sessionKey(liveUuid, member);
    Boolean registered =
        redisTemplate.opsForValue().setIfAbsent(sessionKey, sessionId.toString());
    long now = System.currentTimeMillis();
    redisTemplate.opsForZSet().add(viewersKey(liveUuid), member, now);
    redisTemplate.opsForSet().add(ACTIVE_LIVES_KEY, liveUuid.toString());
    if (Boolean.TRUE.equals(registered)) {
      return sessionId;
    }
    return UUID.fromString(redisTemplate.opsForValue().get(sessionKey));
  }

  @Override
  public boolean refreshHeartbeat(UUID liveUuid, UUID userId, String deviceId, long nowMillis) {
    String member = member(userId, deviceId);
    if (redisTemplate.opsForZSet().score(viewersKey(liveUuid), member) == null) {
      return false;
    }
    redisTemplate.opsForZSet().add(viewersKey(liveUuid), member, nowMillis);
    return true;
  }

  // ZREM의 결과로 지운 쪽을 정하므로, 같은 시청자의 동시 퇴장도 한 번만 성공한다.
  @Override
  public Optional<UUID> removeViewer(UUID liveUuid, UUID userId, String deviceId) {
    return removeMember(liveUuid, member(userId, deviceId));
  }

  @Override
  public List<StaleViewer> findStaleViewers(UUID liveUuid, long cutoffMillis) {
    Set<ZSetOperations.TypedTuple<String>> tuples =
        redisTemplate.opsForZSet().rangeByScoreWithScores(viewersKey(liveUuid), 0, cutoffMillis);
    if (tuples == null) {
      return List.of();
    }
    return tuples.stream()
        .map(tuple -> toStaleViewer(tuple.getValue(), tuple.getScore()))
        .toList();
  }

  // 점수를 다시 읽어서 여전히 끊긴 상태일 때만 지운다. 확인과 삭제 사이의 아주 짧은 틈은 남아 있다.
  @Override
  public Optional<UUID> removeIfStale(UUID liveUuid, UUID userId, String deviceId,
      long cutoffMillis) {
    String member = member(userId, deviceId);
    Double score = redisTemplate.opsForZSet().score(viewersKey(liveUuid), member);
    if (score == null || score > cutoffMillis) {
      return Optional.empty();
    }
    return removeMember(liveUuid, member);
  }

  @Override
  public Optional<UUID> switchCurrentLive(UUID userId, String deviceId, UUID liveUuid) {
    String previous = redisTemplate.opsForValue()
        .getAndSet(currentLiveKey(userId, deviceId), liveUuid.toString());
    return previous == null ? Optional.empty() : Optional.of(UUID.fromString(previous));
  }

  @Override
  public void deactivateIfEmpty(UUID liveUuid) {
    Long remaining = redisTemplate.opsForZSet().zCard(viewersKey(liveUuid));
    if (remaining == null || remaining == 0) {
      redisTemplate.opsForSet().remove(ACTIVE_LIVES_KEY, liveUuid.toString());
    }
  }

  @Override
  public List<UUID> findActiveLiveUuids() {
    Set<String> liveIds = redisTemplate.opsForSet().members(ACTIVE_LIVES_KEY);
    if (liveIds == null) {
      return List.of();
    }
    return liveIds.stream().map(UUID::fromString).toList();
  }

  // 누적 입장자는 회원 ID 기준 Set이라 같은 회원이 여러 번 들어와도 한 번만 센다.
  @Override
  public void addVisitor(UUID liveUuid, UUID userId) {
    redisTemplate.opsForSet().add(VISITORS_KEY_PREFIX + liveUuid, userId.toString());
  }

  @Override
  public long countViewers(UUID liveUuid) {
    Long count = redisTemplate.opsForZSet().zCard(viewersKey(liveUuid));
    return count == null ? 0 : count;
  }

  @Override
  public long countVisitors(UUID liveUuid) {
    Long count = redisTemplate.opsForSet().size(VISITORS_KEY_PREFIX + liveUuid);
    return count == null ? 0 : count;
  }

  private Optional<UUID> removeMember(UUID liveUuid, String member) {
    String sessionKey = sessionKey(liveUuid, member);
    String sessionValue = redisTemplate.opsForValue().get(sessionKey);
    Long removed = redisTemplate.opsForZSet().remove(viewersKey(liveUuid), member);
    redisTemplate.delete(sessionKey);
    if (removed == null || removed == 0 || sessionValue == null) {
      return Optional.empty();
    }
    return Optional.of(UUID.fromString(sessionValue));
  }

  private static StaleViewer toStaleViewer(String member, Double score) {
    String[] parts = member.split(":", 2);
    return new StaleViewer(UUID.fromString(parts[0]), parts[1],
        score == null ? 0 : score.longValue());
  }

  private static String member(UUID userId, String deviceId) {
    return userId + ":" + deviceId;
  }

  private static String sessionKey(UUID liveUuid, String member) {
    return SESSION_KEY_PREFIX + liveUuid + ":" + member;
  }

  private static String viewersKey(UUID liveUuid) {
    return VIEWERS_KEY_PREFIX + liveUuid;
  }

  private static String currentLiveKey(UUID userId, String deviceId) {
    return CURRENT_LIVE_KEY_PREFIX + member(userId, deviceId);
  }
}

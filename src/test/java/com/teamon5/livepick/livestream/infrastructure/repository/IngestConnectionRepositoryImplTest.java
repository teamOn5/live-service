package com.teamon5.livepick.livestream.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@SuppressWarnings("unchecked")
class IngestConnectionRepositoryImplTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final String KEY = "live:stream:ingest-connected:" + LIVE_ID;

  private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
  private final IngestConnectionRepositoryImpl repository =
      new IngestConnectionRepositoryImpl(redisTemplate);

  @Test
  void 연결되면_방송_ID_키를_90초_TTL로_저장한다() {
    ValueOperations<String, String> values = mock(ValueOperations.class);
    when(redisTemplate.opsForValue()).thenReturn(values);

    repository.connect(LIVE_ID);

    verify(values).set(KEY, "1", Duration.ofSeconds(90));
  }

  @Test
  void 끊기면_방송_ID_키를_지운다() {
    repository.disconnect(LIVE_ID);

    verify(redisTemplate).delete(KEY);
  }

  @Test
  void 키가_있으면_연결된_것으로_본다() {
    when(redisTemplate.hasKey(KEY)).thenReturn(true);

    assertThat(repository.isConnected(LIVE_ID)).isTrue();
  }

  @Test
  void 끊김_횟수는_원자적으로_늘리고_24시간_TTL을_건다() {
    String countKey = "live:stream:disconnect-count:" + LIVE_ID;
    ValueOperations<String, String> values = mock(ValueOperations.class);
    when(redisTemplate.opsForValue()).thenReturn(values);
    when(values.increment(countKey)).thenReturn(2L);

    assertThat(repository.increaseDisconnectCount(LIVE_ID)).isEqualTo(2L);
    verify(redisTemplate).expire(countKey, Duration.ofHours(24));
  }

  @Test
  void 송출_점검을_통과하면_방송_ID_키를_10분_TTL로_저장한다() {
    ValueOperations<String, String> values = mock(ValueOperations.class);
    when(redisTemplate.opsForValue()).thenReturn(values);

    repository.markChecked(LIVE_ID);

    verify(values).set("live:stream:ingest-checked:" + LIVE_ID, "1", Duration.ofMinutes(10));
  }

  @Test
  void 점검_키가_있으면_점검_완료로_본다() {
    when(redisTemplate.hasKey("live:stream:ingest-checked:" + LIVE_ID)).thenReturn(true);

    assertThat(repository.isChecked(LIVE_ID)).isTrue();
  }

  @Test
  void 키가_없거나_조회_결과가_없으면_연결되지_않은_것으로_본다() {
    when(redisTemplate.hasKey(KEY)).thenReturn(false);
    assertThat(repository.isConnected(LIVE_ID)).isFalse();

    when(redisTemplate.hasKey(KEY)).thenReturn(null);
    assertThat(repository.isConnected(LIVE_ID)).isFalse();
  }
}

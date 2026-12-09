package com.teamon5.livepick.liveview.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ZSetOperations;

@SuppressWarnings("unchecked")
class ViewerSessionRepositoryImplTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final String DEVICE_ID = "device-1";
  private static final String SESSION_KEY = "live:viewer:session:" + LIVE_ID + ":" + DEVICE_ID;
  private static final String VIEWERS_KEY = "live:viewers:" + LIVE_ID;
  private static final String VISITORS_KEY = "live:visitors:" + LIVE_ID;

  private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
  private final ValueOperations<String, String> values = mock(ValueOperations.class);
  private final ZSetOperations<String, String> zSet = mock(ZSetOperations.class);
  private final SetOperations<String, String> set = mock(SetOperations.class);
  private final ViewerSessionRepositoryImpl repository =
      new ViewerSessionRepositoryImpl(redisTemplate);

  @Test
  void 처음_입장하면_세션을_저장하고_시청자_ZSET에_넣는다() {
    UUID sessionId = UUID.randomUUID();
    when(redisTemplate.opsForValue()).thenReturn(values);
    when(redisTemplate.opsForZSet()).thenReturn(zSet);
    when(values.setIfAbsent(SESSION_KEY, sessionId.toString())).thenReturn(true);

    UUID result = repository.registerOrGet(LIVE_ID, DEVICE_ID, sessionId);

    assertThat(result).isEqualTo(sessionId);
    verify(zSet).add(eq(VIEWERS_KEY), eq(DEVICE_ID), anyDouble());
  }

  @Test
  void 이미_입장한_기기면_기존_세션을_돌려주고_ZSET에_다시_넣지_않는다() {
    UUID existing = UUID.randomUUID();
    when(redisTemplate.opsForValue()).thenReturn(values);
    when(values.setIfAbsent(eq(SESSION_KEY), anyString())).thenReturn(false);
    when(values.get(SESSION_KEY)).thenReturn(existing.toString());

    UUID result = repository.registerOrGet(LIVE_ID, DEVICE_ID, UUID.randomUUID());

    assertThat(result).isEqualTo(existing);
    verify(redisTemplate, never()).opsForZSet();
  }

  @Test
  void 누적_입장자는_회원_ID를_Set에_넣는다() {
    when(redisTemplate.opsForSet()).thenReturn(set);

    repository.addVisitor(LIVE_ID, USER_ID);

    verify(set).add(VISITORS_KEY, USER_ID.toString());
  }

  @Test
  void 누적_입장자_수는_Set_크기다() {
    when(redisTemplate.opsForSet()).thenReturn(set);
    when(set.size(VISITORS_KEY)).thenReturn(4L);

    assertThat(repository.countVisitors(LIVE_ID)).isEqualTo(4L);
  }

  @Test
  void 시청자_수는_ZSET_원소_개수다() {
    when(redisTemplate.opsForZSet()).thenReturn(zSet);
    when(zSet.zCard(VIEWERS_KEY)).thenReturn(5L);

    assertThat(repository.countViewers(LIVE_ID)).isEqualTo(5L);
  }
}

package com.teamon5.livepick.liveview.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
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
  private static final String MEMBER = USER_ID + ":" + DEVICE_ID;
  private static final String SESSION_KEY = "live:viewer:session:" + LIVE_ID + ":" + MEMBER;
  private static final String VIEWERS_KEY = "live:viewers:" + LIVE_ID;
  private static final String VISITORS_KEY = "live:visitors:" + LIVE_ID;
  private static final String ACTIVE_LIVES_KEY = "live:viewer:active-lives";

  private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
  private final ValueOperations<String, String> values = mock(ValueOperations.class);
  private final ZSetOperations<String, String> zSet = mock(ZSetOperations.class);
  private final SetOperations<String, String> set = mock(SetOperations.class);
  private final ViewerSessionRepositoryImpl repository =
      new ViewerSessionRepositoryImpl(redisTemplate);

  private void stubOperations() {
    when(redisTemplate.opsForValue()).thenReturn(values);
    when(redisTemplate.opsForZSet()).thenReturn(zSet);
    when(redisTemplate.opsForSet()).thenReturn(set);
  }

  @Test
  void 처음_입장하면_세션을_저장하고_회원_기기_키로_ZSET과_활성_라이브에_넣는다() {
    stubOperations();
    UUID sessionId = UUID.randomUUID();
    when(values.setIfAbsent(SESSION_KEY, sessionId.toString())).thenReturn(true);

    UUID result = repository.registerOrGet(LIVE_ID, USER_ID, DEVICE_ID, sessionId);

    assertThat(result).isEqualTo(sessionId);
    verify(zSet).add(eq(VIEWERS_KEY), eq(MEMBER), anyDouble());
    verify(set).add(ACTIVE_LIVES_KEY, LIVE_ID.toString());
  }

  @Test
  void 이미_입장한_기기면_기존_세션을_돌려주고_하트비트_시각을_갱신한다() {
    stubOperations();
    UUID existing = UUID.randomUUID();
    when(values.setIfAbsent(eq(SESSION_KEY), anyString())).thenReturn(false);
    when(values.get(SESSION_KEY)).thenReturn(existing.toString());

    UUID result = repository.registerOrGet(LIVE_ID, USER_ID, DEVICE_ID, UUID.randomUUID());

    assertThat(result).isEqualTo(existing);
    verify(zSet).add(eq(VIEWERS_KEY), eq(MEMBER), anyDouble());
  }

  @Test
  void 세션이_있으면_하트비트_시각을_갱신하고_true를_돌려준다() {
    stubOperations();
    when(zSet.score(VIEWERS_KEY, MEMBER)).thenReturn(1000.0);

    boolean refreshed = repository.refreshHeartbeat(LIVE_ID, USER_ID, DEVICE_ID, 5000L);

    assertThat(refreshed).isTrue();
    verify(zSet).add(VIEWERS_KEY, MEMBER, 5000.0);
  }

  @Test
  void 세션이_없으면_하트비트를_갱신하지_않고_false를_돌려준다() {
    stubOperations();
    when(zSet.score(VIEWERS_KEY, MEMBER)).thenReturn(null);

    boolean refreshed = repository.refreshHeartbeat(LIVE_ID, USER_ID, DEVICE_ID, 5000L);

    assertThat(refreshed).isFalse();
    verify(zSet, org.mockito.Mockito.never()).add(anyString(), anyString(), anyDouble());
  }

  @Test
  void 오래된_시청자는_ZSET에서_지우고_세션_키도_지운다() {
    stubOperations();
    when(zSet.rangeByScore(VIEWERS_KEY, 0, 4000L)).thenReturn(Set.of(MEMBER));
    when(zSet.zCard(VIEWERS_KEY)).thenReturn(2L);

    repository.removeStaleViewers(LIVE_ID, 4000L);

    verify(zSet).removeRangeByScore(VIEWERS_KEY, 0, 4000L);
    verify(redisTemplate).delete(List.of(SESSION_KEY));
    verify(set, org.mockito.Mockito.never()).remove(anyString(), anyString());
  }

  @Test
  void 시청자를_지우면_지운_세션_ID를_돌려주고_세션_키도_지운다() {
    stubOperations();
    UUID sessionId = UUID.randomUUID();
    when(values.get(SESSION_KEY)).thenReturn(sessionId.toString());
    when(zSet.remove(VIEWERS_KEY, MEMBER)).thenReturn(1L);

    java.util.Optional<UUID> result = repository.removeViewer(LIVE_ID, USER_ID, DEVICE_ID);

    assertThat(result).contains(sessionId);
    verify(redisTemplate).delete(SESSION_KEY);
  }

  @Test
  void 이미_없는_시청자면_빈_값을_돌려준다() {
    stubOperations();
    when(values.get(SESSION_KEY)).thenReturn(null);
    when(zSet.remove(VIEWERS_KEY, MEMBER)).thenReturn(0L);

    assertThat(repository.removeViewer(LIVE_ID, USER_ID, DEVICE_ID)).isEmpty();
  }

  @Test
  void 시청자가_모두_빠지면_활성_라이브에서도_뺀다() {
    stubOperations();
    when(zSet.rangeByScore(VIEWERS_KEY, 0, 4000L)).thenReturn(Set.of(MEMBER));
    when(zSet.zCard(VIEWERS_KEY)).thenReturn(0L);

    repository.removeStaleViewers(LIVE_ID, 4000L);

    verify(set).remove(ACTIVE_LIVES_KEY, LIVE_ID.toString());
  }

  @Test
  void 활성_라이브_목록을_UUID로_돌려준다() {
    stubOperations();
    when(set.members(ACTIVE_LIVES_KEY)).thenReturn(Set.of(LIVE_ID.toString()));

    assertThat(repository.findActiveLiveUuids()).containsExactly(LIVE_ID);
  }

  @Test
  void 누적_입장자는_회원_ID를_Set에_넣는다() {
    stubOperations();

    repository.addVisitor(LIVE_ID, USER_ID);

    verify(set).add(VISITORS_KEY, USER_ID.toString());
  }

  @Test
  void 누적_입장자_수는_Set_크기다() {
    stubOperations();
    when(set.size(VISITORS_KEY)).thenReturn(4L);

    assertThat(repository.countVisitors(LIVE_ID)).isEqualTo(4L);
  }

  @Test
  void 시청자_수는_ZSET_원소_개수다() {
    stubOperations();
    when(zSet.zCard(VIEWERS_KEY)).thenReturn(5L);

    assertThat(repository.countViewers(LIVE_ID)).isEqualTo(5L);
  }
}

package com.teamon5.livepick.liveproduct.infrastructure.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

@SuppressWarnings("unchecked")
class LiveProductLockImplTest {

  private static final UUID LIVE_UUID = UUID.randomUUID();
  private static final String KEY = "live:product-lock:live:" + LIVE_UUID;

  private final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
  private final ValueOperations<String, String> values = mock(ValueOperations.class);
  private final LiveProductLockImpl lock = new LiveProductLockImpl(redisTemplate);

  @BeforeEach
  void setUp() {
    when(redisTemplate.opsForValue()).thenReturn(values);
  }

  @Test
  void 락을_잡으면_작업을_실행하고_내_토큰으로_해제한다() {
    when(values.setIfAbsent(eq(KEY), anyString(), eq(Duration.ofSeconds(10)))).thenReturn(true);

    assertThat(lock.execute(LIVE_UUID, () -> "done")).isEqualTo("done");

    ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
    verify(values).setIfAbsent(eq(KEY), token.capture(), any(Duration.class));
    verify(redisTemplate).execute(any(RedisScript.class), eq(List.of(KEY)),
        eq(token.getValue()));
  }

  @Test
  void 작업이_실패해도_락을_해제한다() {
    when(values.setIfAbsent(eq(KEY), anyString(), any(Duration.class))).thenReturn(true);
    RuntimeException failure = new RuntimeException("fail");

    assertThatThrownBy(() -> lock.execute(LIVE_UUID, () -> {
      throw failure;
    })).isSameAs(failure);
    verify(redisTemplate).execute(any(RedisScript.class), eq(List.of(KEY)), anyString());
  }

  @Test
  void 이미_잡힌_락이면_409이고_작업과_해제를_하지_않는다() {
    when(values.setIfAbsent(eq(KEY), anyString(), any(Duration.class))).thenReturn(false);

    assertThatThrownBy(() -> lock.execute(LIVE_UUID, () -> {
      throw new AssertionError("실행되면 안 된다");
    }))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode")
        .isEqualTo(LiveProductErrorCode.LIVE_PRODUCT_UPDATE_IN_PROGRESS);
    verify(redisTemplate, never()).execute(any(RedisScript.class), any(List.class), any());
  }
}

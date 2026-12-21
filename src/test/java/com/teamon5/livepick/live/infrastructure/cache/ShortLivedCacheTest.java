package com.teamon5.livepick.live.infrastructure.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ShortLivedCacheTest {

  private static final Duration TTL = Duration.ofSeconds(2);

  private final AtomicLong nanos = new AtomicLong();
  private final ShortLivedCache<String, String> cache =
      new ShortLivedCache<>(TTL, 100, nanos::get);

  @Test
  void TTL_안의_같은_키는_로더를_한_번만_실행한다() {
    AtomicInteger loads = new AtomicInteger();

    String first = cache.get("live", key -> "v" + loads.incrementAndGet());
    nanos.addAndGet(Duration.ofSeconds(1).toNanos());
    String second = cache.get("live", key -> "v" + loads.incrementAndGet());

    assertThat(first).isEqualTo("v1");
    assertThat(second).isEqualTo("v1");
    assertThat(loads.get()).isEqualTo(1);
  }

  @Test
  void TTL이_지나면_다시_로드한다() {
    AtomicInteger loads = new AtomicInteger();
    cache.get("live", key -> "v" + loads.incrementAndGet());

    nanos.addAndGet(TTL.toNanos());
    String reloaded = cache.get("live", key -> "v" + loads.incrementAndGet());

    assertThat(reloaded).isEqualTo("v2");
    assertThat(loads.get()).isEqualTo(2);
  }

  @Test
  void null은_저장하지_않아서_다음_요청에서_다시_로드한다() {
    AtomicInteger loads = new AtomicInteger();

    assertThat(cache.get("missing", key -> null)).isNull();
    String value = cache.get("missing", key -> {
      loads.incrementAndGet();
      return "found";
    });

    assertThat(value).isEqualTo("found");
    assertThat(loads.get()).isEqualTo(1);
  }

  @Test
  void 로더가_실패하면_예외를_그대로_던지고_캐시하지_않는다() {
    assertThatThrownBy(() -> cache.get("live", key -> {
      throw new IllegalStateException("db down");
    })).isInstanceOf(IllegalStateException.class).hasMessage("db down");

    assertThat(cache.get("live", key -> "recovered")).isEqualTo("recovered");
  }

  @Test
  void 최대_개수를_넘으면_전체를_비우고_새_항목만_저장한다() {
    ShortLivedCache<Integer, String> small = new ShortLivedCache<>(TTL, 2, nanos::get);
    small.get(1, key -> "a");
    small.get(2, key -> "b");

    small.get(3, key -> "c");

    AtomicInteger loads = new AtomicInteger();
    assertThat(small.get(3, key -> {
      loads.incrementAndGet();
      return "c2";
    })).isEqualTo("c");
    assertThat(loads.get()).isZero();
  }

  @Test
  void 같은_키_동시_요청은_로더를_한_번만_실행하고_모두_같은_값을_받는다() throws Exception {
    int threads = 20;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    AtomicInteger loads = new AtomicInteger();
    List<Future<String>> results = new ArrayList<>();
    try {
      for (int i = 0; i < threads; i++) {
        results.add(pool.submit(() -> {
          start.await();
          return cache.get("hot", key -> {
            loads.incrementAndGet();
            try {
              release.await();
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
            return "value";
          });
        }));
      }
      start.countDown();
      Thread.sleep(200);
      release.countDown();

      for (Future<String> result : results) {
        assertThat(result.get(5, TimeUnit.SECONDS)).isEqualTo("value");
      }
      assertThat(loads.get()).isEqualTo(1);
    } finally {
      pool.shutdownNow();
    }
  }
}

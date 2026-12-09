package com.teamon5.livepick.liveview.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class ViewerSessionRepositoryConcurrencyTest {

  private static final int REQUESTS = 20;

  @Container
  static GenericContainer<?> redis =
      new GenericContainer<>("redis:7-alpine").withExposedPorts(6379);

  private final UUID liveId = UUID.randomUUID();
  private final UUID userId = UUID.randomUUID();
  private LettuceConnectionFactory connectionFactory;
  private ViewerSessionRepositoryImpl repository;

  @BeforeEach
  void setUp() {
    connectionFactory = new LettuceConnectionFactory(redis.getHost(), redis.getMappedPort(6379));
    connectionFactory.afterPropertiesSet();
    repository = new ViewerSessionRepositoryImpl(new StringRedisTemplate(connectionFactory));
  }

  @AfterEach
  void tearDown() {
    connectionFactory.destroy();
  }

  @Test
  void 같은_기기가_동시에_입장해도_세션은_하나이고_시청자는_한_명이다() throws InterruptedException {
    Set<UUID> sessionIds = ConcurrentHashMap.newKeySet();

    runConcurrently(i -> sessionIds.add(repository.registerOrGet(liveId, userId, "same-device",
        UUID.randomUUID())));

    assertThat(sessionIds).hasSize(1);
    assertThat(repository.countViewers(liveId)).isEqualTo(1L);
  }

  @Test
  void 서로_다른_기기가_동시에_입장하면_기기_수만큼_시청자가_집계된다() throws InterruptedException {
    runConcurrently(i -> repository.registerOrGet(liveId, userId, "device-" + i,
        UUID.randomUUID()));

    assertThat(repository.countViewers(liveId)).isEqualTo((long) REQUESTS);
  }

  @Test
  void 같은_회원이_여러_기기로_동시에_입장해도_누적_입장자는_한_명이다() throws InterruptedException {
    runConcurrently(i -> repository.addVisitor(liveId, userId));

    assertThat(repository.countVisitors(liveId)).isEqualTo(1L);
  }

  @Test
  void 같은_시청자가_동시에_퇴장해도_한_번만_지워진다() throws InterruptedException {
    repository.registerOrGet(liveId, userId, "same-device", UUID.randomUUID());
    AtomicInteger removedCount = new AtomicInteger();

    runConcurrently(i -> {
      if (repository.removeViewer(liveId, userId, "same-device").isPresent()) {
        removedCount.incrementAndGet();
      }
    });

    assertThat(removedCount.get()).isEqualTo(1);
    assertThat(repository.countViewers(liveId)).isZero();
  }

  private void runConcurrently(IntConsumer action) throws InterruptedException {
    ExecutorService executor = Executors.newFixedThreadPool(REQUESTS);
    CountDownLatch startGate = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(REQUESTS);
    IntStream.range(0, REQUESTS).forEach(i -> executor.submit(() -> {
      try {
        startGate.await();
        action.accept(i);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      } finally {
        done.countDown();
      }
    }));
    startGate.countDown();
    assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
    executor.shutdownNow();
  }
}

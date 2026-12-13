package com.teamon5.livepick.livecoupon.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.error.ErrorCode;
import com.teamon5.livepick.live.application.client.ShopCouponClient;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponServiceImpl;
import com.teamon5.livepick.livecoupon.domain.exception.LiveCouponErrorCode;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.entity.LiveCouponEntity;
import com.teamon5.livepick.livecoupon.infrastructure.mysql.repository.LiveCouponJpaRepository;
import com.teamon5.livepick.livecoupon.infrastructure.redis.LiveCouponLockImpl;
import com.teamon5.livepick.livecoupon.infrastructure.repository.LiveCouponRepositoryImpl;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({LiveCouponServiceImpl.class, LiveCouponRepositoryImpl.class})
class LiveCouponConcurrencyTest {

  private static final int REQUEST_COUNT = 10;
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4"))
      .withExposedPorts(6379);

  @Autowired
  private LiveCouponService liveCouponService;

  @Autowired
  private LiveCouponJpaRepository jpaRepository;

  @Autowired
  private PlatformTransactionManager transactionManager;

  private LettuceConnectionFactory connectionFactory;
  private LiveCouponFacade facade;

  @BeforeEach
  void setUp() {
    connectionFactory = new LettuceConnectionFactory(
        new RedisStandaloneConfiguration(redis.getHost(), redis.getMappedPort(6379)));
    connectionFactory.afterPropertiesSet();
    connectionFactory.start();
    facade = new LiveCouponFacade(mock(ShopPermissionService.class),
        new LiveCouponLockImpl(new StringRedisTemplate(connectionFactory)),
        new TransactionTemplate(transactionManager), mock(LiveQueryService.class),
        liveCouponService);
  }

  @AfterEach
  void tearDown() {
    jpaRepository.deleteAll();
    connectionFactory.destroy();
  }

  @Test
  void 쿠폰_4개가_연결된_라이브에_동시에_추가하면_5개만_저장되고_나머지는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    jpaRepository.saveAll(IntStream.range(0, 4)
        .mapToObj(i -> new LiveCouponEntity(null, liveUuid, UUID.randomUUID(), null, null, i,
            LocalDateTime.of(2026, 12, 1, 9, 0)))
        .toList());

    List<ErrorCode> results = addConcurrently(i -> () -> add(liveUuid, UUID.randomUUID()));

    assertThat(jpaRepository.findAllByLiveUuid(liveUuid)).hasSize(5);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(LiveCouponErrorCode.LIVE_COUPON_LIMIT_EXCEEDED,
            LiveCouponErrorCode.LIVE_COUPON_UPDATE_IN_PROGRESS);
  }

  @Test
  void 같은_쿠폰을_동시에_추가하면_1건만_저장되고_나머지는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID coupon = UUID.randomUUID();

    List<ErrorCode> results = addConcurrently(i -> () -> add(liveUuid, coupon));

    assertThat(jpaRepository.findAllByLiveUuid(liveUuid)).hasSize(1);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(LiveErrorCode.DUPLICATE_LIVE_ITEM,
            LiveCouponErrorCode.LIVE_COUPON_UPDATE_IN_PROGRESS);
  }

  @Test
  void 같은_쿠폰을_동시에_삭제하면_1건만_지워지고_나머지는_404_또는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID coupon = UUID.randomUUID();
    jpaRepository.save(new LiveCouponEntity(null, liveUuid, coupon, null, null, 0,
        LocalDateTime.of(2026, 12, 1, 9, 0)));

    List<ErrorCode> results = addConcurrently(i -> () -> remove(liveUuid, coupon));

    assertThat(jpaRepository.findAllByLiveUuid(liveUuid)).isEmpty();
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(CommonErrorCode.NOT_FOUND,
            LiveCouponErrorCode.LIVE_COUPON_UPDATE_IN_PROGRESS);
  }

  @Test
  void 같은_라이브의_잠긴_쿠폰을_동시에_판정하면_공개_처리가_한_번만_저장되고_모두_예외없이_끝난다()
      throws Exception {
    UUID liveUuid = UUID.randomUUID();
    jpaRepository.save(new LiveCouponEntity(null, liveUuid, UUID.randomUUID(), 3, null, 0,
        LocalDateTime.of(2026, 12, 1, 9, 0)));
    LiveQueryService liveQueryService = mock(LiveQueryService.class);
    when(liveQueryService.getStatus(liveUuid)).thenReturn(LiveStatus.RUNNING);
    LiveViewerSessionService liveViewerSessionService = mock(LiveViewerSessionService.class);
    when(liveViewerSessionService.countViewers(liveUuid))
        .thenReturn(new ViewerCountResult(5, 5));
    LiveCouponUnlockFacade unlockFacade = new LiveCouponUnlockFacade(liveQueryService,
        liveViewerSessionService, mock(ShopCouponClient.class), liveCouponService,
        new LiveCouponLockImpl(new StringRedisTemplate(connectionFactory)),
        new TransactionTemplate(transactionManager));
    LocalDateTime now = LocalDateTime.of(2026, 12, 1, 9, 5);

    List<ErrorCode> results = addConcurrently(i -> () -> {
      try {
        unlockFacade.unlockReached(now);
        return null;
      } catch (BusinessException e) {
        return e.getErrorCode();
      }
    });

    assertThat(results).containsOnlyNulls();
    assertThat(jpaRepository.findAllByLiveUuid(liveUuid)).singleElement()
        .satisfies(entity -> assertThat(entity.getUnlockedAt()).isEqualTo(now));
  }

  private List<ErrorCode> addConcurrently(IntFunction<Callable<ErrorCode>> request)
      throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
    CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<ErrorCode>> futures = new ArrayList<>();
    for (int i = 0; i < REQUEST_COUNT; i++) {
      Callable<ErrorCode> task = request.apply(i);
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return task.call();
      }));
    }
    ready.await();
    start.countDown();

    List<ErrorCode> results = new ArrayList<>();
    for (Future<ErrorCode> future : futures) {
      results.add(future.get(30, TimeUnit.SECONDS));
    }
    executor.shutdown();
    return results;
  }

  private ErrorCode add(UUID liveUuid, UUID coupon) {
    try {
      facade.add(SHOP_ID, USER_ID, liveUuid, List.of(coupon));
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }

  private ErrorCode remove(UUID liveUuid, UUID coupon) {
    try {
      facade.remove(SHOP_ID, USER_ID, liveUuid, coupon);
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }
}

package com.teamon5.livepick.liveproduct.application.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.ErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveproduct.application.dto.LiveProductCommand;
import com.teamon5.livepick.liveproduct.application.service.LiveProductService;
import com.teamon5.livepick.liveproduct.application.service.LiveProductServiceImpl;
import com.teamon5.livepick.liveproduct.domain.exception.LiveProductErrorCode;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;
import com.teamon5.livepick.liveproduct.infrastructure.mysql.repository.LiveProductJpaRepository;
import com.teamon5.livepick.liveproduct.infrastructure.redis.LiveProductLockImpl;
import com.teamon5.livepick.liveproduct.infrastructure.repository.LiveProductRepositoryImpl;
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
@Import({LiveProductServiceImpl.class, LiveProductRepositoryImpl.class})
class LiveProductConcurrencyTest {

  private static final int REQUEST_COUNT = 10;
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID PRODUCT_ID = UUID.randomUUID();
  private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4"))
      .withExposedPorts(6379);

  @Autowired
  private LiveProductService liveProductService;

  @Autowired
  private LiveProductJpaRepository jpaRepository;

  @Autowired
  private PlatformTransactionManager transactionManager;

  private LettuceConnectionFactory connectionFactory;
  private LiveProductFacade facade;

  @BeforeEach
  void setUp() {
    connectionFactory = new LettuceConnectionFactory(
        new RedisStandaloneConfiguration(redis.getHost(), redis.getMappedPort(6379)));
    connectionFactory.afterPropertiesSet();
    connectionFactory.start();
    facade = new LiveProductFacade(mock(ShopPermissionService.class),
        new LiveProductLockImpl(new StringRedisTemplate(connectionFactory)),
        new TransactionTemplate(transactionManager), mock(LiveQueryService.class),
        liveProductService);
  }

  @AfterEach
  void tearDown() {
    jpaRepository.deleteAll();
    connectionFactory.destroy();
  }

  @Test
  void 상품_4개가_연결된_라이브에_동시에_추가하면_5개만_저장되고_나머지는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    link(liveUuid, 4);

    List<ErrorCode> results = concurrently(i -> () -> add(liveUuid, UUID.randomUUID()));

    assertThat(jpaRepository.findByLiveUuid(liveUuid)).hasSize(5);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(LiveProductErrorCode.LIVE_PRODUCT_LIMIT_EXCEEDED,
            LiveProductErrorCode.LIVE_PRODUCT_UPDATE_IN_PROGRESS);
  }

  @Test
  void 같은_옵션을_동시에_추가하면_1건만_저장되고_나머지는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID option = UUID.randomUUID();

    List<ErrorCode> results = concurrently(i -> () -> add(liveUuid, option));

    assertThat(jpaRepository.findByLiveUuid(liveUuid)).hasSize(1);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(LiveErrorCode.DUPLICATE_LIVE_ITEM,
            LiveProductErrorCode.LIVE_PRODUCT_UPDATE_IN_PROGRESS);
  }

  @Test
  void 상품_2개를_동시에_삭제하면_1개는_남고_나머지는_실패한다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    List<UUID> options = link(liveUuid, 2);

    List<ErrorCode> results = concurrently(i -> () -> remove(liveUuid, options.get(i % 2)));

    assertThat(jpaRepository.findByLiveUuid(liveUuid)).hasSize(1);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .isSubsetOf(LiveProductErrorCode.LAST_LIVE_PRODUCT,
            LiveProductErrorCode.LIVE_PRODUCT_NOT_FOUND,
            LiveProductErrorCode.LIVE_PRODUCT_UPDATE_IN_PROGRESS);
  }

  private List<UUID> link(UUID liveUuid, int count) {
    List<UUID> options = IntStream.range(0, count).mapToObj(i -> UUID.randomUUID()).toList();
    jpaRepository.saveAll(IntStream.range(0, count)
        .mapToObj(i -> new LiveProductEntity(null, liveUuid, PRODUCT_ID, options.get(i), i, NOW))
        .toList());
    return options;
  }

  private List<ErrorCode> concurrently(IntFunction<Callable<ErrorCode>> request)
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

  private ErrorCode add(UUID liveUuid, UUID option) {
    try {
      facade.add(SHOP_ID, USER_ID, liveUuid, List.of(new LiveProductCommand(PRODUCT_ID, option)));
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }

  private ErrorCode remove(UUID liveUuid, UUID option) {
    try {
      facade.remove(SHOP_ID, USER_ID, liveUuid, option);
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }
}

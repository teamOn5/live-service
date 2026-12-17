package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveCommandServiceImpl;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.live.infrastructure.repository.LiveRepositoryImpl;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import com.teamon5.livepick.livestream.infrastructure.repository.IngestConnectionRepositoryImpl;
import com.teamon5.livepick.livestream.infrastructure.repository.LiveStreamRepositoryImpl;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({LiveRepositoryImpl.class, LiveStreamRepositoryImpl.class})
class LiveReadyFlowIntegrationTest {

  private static final String TOKEN = "callback-token";
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final LocalDateTime START = LocalDateTime.of(2099, 12, 1, 20, 0);

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
      .withExposedPorts(6379);

  @Autowired
  private LiveRepository liveRepository;

  @Autowired
  private LiveStreamRepository liveStreamRepository;

  @Autowired
  private LiveJpaRepository liveJpaRepository;

  private StringRedisTemplate redisTemplate;
  private LiveStreamService service;

  @BeforeEach
  void setUp() {
    LettuceConnectionFactory factory =
        new LettuceConnectionFactory(redis.getHost(), redis.getMappedPort(6379));
    factory.afterPropertiesSet();
    redisTemplate = new StringRedisTemplate(factory);
    redisTemplate.afterPropertiesSet();

    LiveQueryService liveQueryService = mock(LiveQueryService.class);
    when(liveQueryService.getStatus(any())).thenAnswer(inv ->
        liveRepository.findStatusByLiveUuid(inv.getArgument(0)).orElseThrow());
    when(liveQueryService.getShopLive(any())).thenAnswer(inv ->
        ShopLiveResult.of(liveRepository.findByLiveUuid(inv.getArgument(0)).orElseThrow(), false));
    when(liveQueryService.findCreatedLiveUuidsScheduledBefore(any())).thenAnswer(inv ->
        liveRepository.findCreatedLiveUuidsScheduledBefore(inv.getArgument(0)));

    LiveCommandService liveCommandService = new LiveCommandServiceImpl(liveRepository,
        mock(LiveOutboxRepository.class));
    service = new LiveStreamServiceImpl(liveStreamRepository,
        new IngestConnectionRepositoryImpl(redisTemplate),
        new LiveStreamProperties("rtmps://ingest/live", "https://play/hls",
            "https://play/preview/hls", "rtmp://relay/show", TOKEN),
        liveQueryService, liveCommandService, org.mockito.Mockito.mock(com.teamon5.livepick.live.application.service.LiveReadSyncService.class), mock(ShopPermissionService.class));
  }

  @AfterEach
  void tearDown() {
    liveJpaRepository.deleteAll();
  }

  @Test
  void 송출_점검이_허용되면_10분_TTL로_기록되고_예정_시각이_지나면_준비됨이_된다() {
    UUID liveUuid = saveWaitingLive();

    service.authorizePublish(TOKEN, streamKeyOf(liveUuid));

    assertThat(checkedTtlSeconds(liveUuid)).isBetween(540L, 600L);
    service.markReadyLives(START.plusMinutes(1));
    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.READY);
    service.markReadyLives(START.plusMinutes(2));
    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.READY);
  }

  @Test
  void 송출_점검_전에는_예정_시각이_지나도_준비됨이_되지_않는다() {
    UUID liveUuid = saveWaitingLive();

    service.markReadyLives(START.plusMinutes(1));

    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.CREATED);
  }

  @Test
  void 예정_시각_전에는_점검이_있어도_준비됨이_되지_않는다() {
    UUID liveUuid = saveWaitingLive();
    service.authorizePublish(TOKEN, streamKeyOf(liveUuid));

    service.markReadyLives(START.minusMinutes(1));

    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.CREATED);
  }

  @Test
  void 점검_기록이_실제로_만료되면_예정_시각이_지나도_준비됨이_되지_않는다() throws InterruptedException {
    UUID liveUuid = saveWaitingLive();
    service.authorizePublish(TOKEN, streamKeyOf(liveUuid));
    redisTemplate.expire(checkedKey(liveUuid), Duration.ofMillis(100));
    waitUntilExpired(liveUuid);

    service.markReadyLives(START.plusMinutes(1));

    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.CREATED);
  }

  @Test
  void 송출이_이어지면_점검_기록의_TTL이_다시_10분이_된다() {
    UUID liveUuid = saveWaitingLive();
    String streamKey = streamKeyOf(liveUuid);
    service.authorizePublish(TOKEN, streamKey);
    redisTemplate.expire(checkedKey(liveUuid), Duration.ofSeconds(30));

    service.keepPublish(TOKEN, streamKey);

    assertThat(checkedTtlSeconds(liveUuid)).isBetween(540L, 600L);
  }

  private UUID saveWaitingLive() {
    Live live = Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트",
        null, START, START.plusHours(1), START.minusHours(1));
    liveRepository.save(live);
    service.create(live.getLiveUuid());
    return live.getLiveUuid();
  }

  private String streamKeyOf(UUID liveUuid) {
    return liveStreamRepository.findByLiveUuid(liveUuid).orElseThrow().getStreamKey();
  }

  private LiveStatus statusOf(UUID liveUuid) {
    return liveRepository.findStatusByLiveUuid(liveUuid).orElseThrow();
  }

  private String checkedKey(UUID liveUuid) {
    return "live:stream:ingest-checked:" + liveUuid;
  }

  private Long checkedTtlSeconds(UUID liveUuid) {
    return redisTemplate.getExpire(checkedKey(liveUuid), TimeUnit.SECONDS);
  }

  private void waitUntilExpired(UUID liveUuid) throws InterruptedException {
    long deadline = System.currentTimeMillis() + 2_000;
    while (Boolean.TRUE.equals(redisTemplate.hasKey(checkedKey(liveUuid)))
        && System.currentTimeMillis() < deadline) {
      Thread.sleep(20);
    }
    assertThat(redisTemplate.hasKey(checkedKey(liveUuid))).isFalse();
  }
}

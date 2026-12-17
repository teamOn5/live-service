package com.teamon5.livepick.livestream.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveCommandServiceImpl;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.live.infrastructure.repository.LiveRepositoryImpl;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.application.facade.LiveEndFacade;
import com.teamon5.livepick.livestream.application.facade.LiveStartFacade;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import com.teamon5.livepick.livestream.infrastructure.repository.IngestConnectionRepositoryImpl;
import com.teamon5.livepick.livestream.infrastructure.repository.LiveStreamRepositoryImpl;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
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
class LiveBroadcastFlowIntegrationTest {

  private static final String TOKEN = "callback-token";
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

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

  private LiveQueryService liveQueryService;
  private LiveCommandService liveCommandService;
  private LiveStreamService liveStreamService;
  private LiveStartFacade startFacade;
  private LiveEndFacade endFacade;

  @BeforeEach
  void setUp() {
    LettuceConnectionFactory factory =
        new LettuceConnectionFactory(redis.getHost(), redis.getMappedPort(6379));
    factory.afterPropertiesSet();
    StringRedisTemplate redisTemplate = new StringRedisTemplate(factory);
    redisTemplate.afterPropertiesSet();

    liveQueryService = mock(LiveQueryService.class);
    when(liveQueryService.getStatus(any())).thenAnswer(inv ->
        liveRepository.findStatusByLiveUuid(inv.getArgument(0)).orElseThrow());
    when(liveQueryService.getShopLive(any())).thenAnswer(inv ->
        ShopLiveResult.of(liveRepository.findByLiveUuid(inv.getArgument(0)).orElseThrow(), false));

    ShopPermissionService shopPermissionService = mock(ShopPermissionService.class);
    liveCommandService = new LiveCommandServiceImpl(liveRepository,
        mock(LiveOutboxRepository.class));
    liveStreamService = new LiveStreamServiceImpl(liveStreamRepository,
        new IngestConnectionRepositoryImpl(redisTemplate),
        new LiveStreamProperties("rtmps://ingest/live", "https://play/hls",
            "https://play/preview/hls", "rtmp://relay/show", TOKEN),
        liveQueryService, liveCommandService, org.mockito.Mockito.mock(com.teamon5.livepick.live.application.service.LiveReadSyncService.class), shopPermissionService);
    startFacade = new LiveStartFacade(shopPermissionService, liveQueryService,
        liveStreamService, liveCommandService);
    endFacade = new LiveEndFacade(shopPermissionService, liveQueryService, liveCommandService);
  }

  @AfterEach
  void tearDown() {
    liveJpaRepository.deleteAll();
  }

  @Test
  void 생성_후_송출_점검_시작_판매자_종료까지_이어지고_종료된_방송은_다시_송출할_수_없다() {
    LocalDateTime now = LocalDateTime.now(LIVE_ZONE);
    UUID liveUuid = createLive(now);
    String streamKey = streamKeyOf(liveUuid);

    assertThatThrownBy(() -> startFacade.start(USER_ID, liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);

    liveStreamService.authorizePublish(TOKEN, streamKey);
    LivePreflightResult preflight = liveStreamService.preflight(
        liveQueryService.getShopLive(liveUuid));
    assertThat(preflight.ingestConnected()).isTrue();
    assertThat(preflight.canStart()).isTrue();

    startFacade.start(USER_ID, liveUuid);
    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.RUNNING);

    endFacade.end(USER_ID, liveUuid);
    Live ended = liveRepository.findByLiveUuid(liveUuid).orElseThrow();
    assertThat(ended.getStatus()).isEqualTo(LiveStatus.TERMINATED);
    assertThat(ended.getEndReason()).isEqualTo(LiveEndReason.SELLER_ENDED);
    assertThat(ended.getEndedBy()).isEqualTo(USER_ID);
    assertThat(ended.getEndedAt()).isNotNull();

    liveStreamService.endPublish(TOKEN, streamKey);
    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.TERMINATED);

    assertThatThrownBy(() -> liveStreamService.keepPublish(TOKEN, streamKey))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    assertThatThrownBy(() -> liveStreamService.authorizePublish(TOKEN, streamKey))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    assertThatThrownBy(() -> endFacade.end(USER_ID, liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
  }

  private UUID createLive(LocalDateTime now) {
    Live live = Live.create(SHOP_ID, USER_ID, LiveCategory.FASHION, 1L, "겨울 니트", null,
        now.minusMinutes(1), now.plusHours(1), now.minusHours(2));
    liveRepository.save(live);
    liveStreamService.create(live.getLiveUuid());
    return live.getLiveUuid();
  }

  private String streamKeyOf(UUID liveUuid) {
    return liveStreamRepository.findByLiveUuid(liveUuid).orElseThrow().getStreamKey();
  }

  private LiveStatus statusOf(UUID liveUuid) {
    return liveRepository.findStatusByLiveUuid(liveUuid).orElseThrow();
  }
}

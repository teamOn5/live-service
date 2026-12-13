package com.teamon5.livepick.livestream.infrastructure.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.livestream.application.facade.LiveStartFacade;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@SpringBootTest(properties = "livestream.ready.check-interval=200")
@ActiveProfiles("test")
@Testcontainers
class LiveReadySchedulerIntegrationTest {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");
  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID USER_ID = UUID.randomUUID();
  private static final String TOKEN = "test-callback-token";
  private static final long WAIT_MILLIS = 15_000;

  @Container
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Container
  static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
      .withExposedPorts(6379);

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", mysql::getJdbcUrl);
    registry.add("spring.datasource.username", mysql::getUsername);
    registry.add("spring.datasource.password", mysql::getPassword);
    registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
    registry.add("spring.data.redis.host", redis::getHost);
    registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    registry.add("live.stream.callback-token", () -> TOKEN);
  }

  // 쇼핑몰 정지 여부는 Mongo 읽기 모델에서 온다. 이 테스트는 정지가 아닌 쇼핑몰만 다룬다.
  @MockitoBean
  private LiveReadRepository liveReadRepository;

  @MockitoBean
  private ShopPermissionService shopPermissionService;

  @Autowired
  private LiveRepository liveRepository;

  @Autowired
  private LiveStreamRepository liveStreamRepository;

  @Autowired
  private LiveStreamService liveStreamService;

  @Autowired
  private LiveStartFacade liveStartFacade;

  @Autowired
  private LiveJpaRepository liveJpaRepository;

  @AfterEach
  void tearDown() {
    liveJpaRepository.deleteAll();
  }

  @Test
  void 송출_점검이_된_예정_라이브는_스케줄러가_준비됨으로_바꾸고_시작하면_방송_중이_된다() throws InterruptedException {
    UUID liveUuid = saveWaitingLive(3);
    liveStreamService.authorizePublish(TOKEN, streamKeyOf(liveUuid));

    awaitStatus(liveUuid, LiveStatus.READY);

    liveStartFacade.start(USER_ID, liveUuid);
    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.RUNNING);
  }

  @Test
  void 송출_점검이_없으면_예정_시각이_지나도_스케줄러가_준비됨으로_바꾸지_않는다() throws InterruptedException {
    UUID liveUuid = saveWaitingLive(1);

    // 스케줄러가 여러 번 돌 시간을 준다(주기 200ms). 점검이 없으므로 상태가 그대로여야 한다.
    Thread.sleep(2_000);

    assertThat(statusOf(liveUuid)).isEqualTo(LiveStatus.CREATED);
  }

  private UUID saveWaitingLive(long startInSeconds) {
    LocalDateTime now = LocalDateTime.now(LIVE_ZONE);
    Live live = Live.create(SHOP_ID, UUID.randomUUID(), LiveCategory.FASHION, 1L, "겨울 니트",
        null, now.plusSeconds(startInSeconds), now.plusHours(1), now);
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

  private void awaitStatus(UUID liveUuid, LiveStatus expected) throws InterruptedException {
    long deadline = System.currentTimeMillis() + WAIT_MILLIS;
    while (statusOf(liveUuid) != expected && System.currentTimeMillis() < deadline) {
      Thread.sleep(100);
    }
    assertThat(statusOf(liveUuid)).isEqualTo(expected);
  }
}

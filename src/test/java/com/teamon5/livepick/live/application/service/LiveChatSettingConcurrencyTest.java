package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.ErrorCode;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.live.infrastructure.repository.LiveOutboxRepositoryImpl;
import com.teamon5.livepick.live.infrastructure.repository.LiveRepositoryImpl;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Testcontainers
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({LiveCommandServiceImpl.class, LiveRepositoryImpl.class, LiveOutboxRepositoryImpl.class})
class LiveChatSettingConcurrencyTest {

  private static final int REQUEST_COUNT = 10;

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Autowired
  private LiveCommandService service;

  @Autowired
  private LiveRepository liveRepository;

  @Autowired
  private LiveJpaRepository liveJpaRepository;

  @AfterEach
  void tearDown() {
    liveJpaRepository.deleteAll();
  }

  @Test
  void 같은_라이브의_채팅_설정을_동시에_바꾸면_일부만_저장되고_나머지는_409이며_저장된_값은_요청한_값이다()
      throws Exception {
    Live live = saveWaitingLive();

    List<ErrorCode> results = runConcurrently(() ->
        service.changeChatEnabled(live.getShopId(), live.getLiveUuid(), false));

    long saved = results.stream().filter(Objects::isNull).count();
    assertThat(saved).isGreaterThanOrEqualTo(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .containsOnly(LiveErrorCode.LIVE_VERSION_CONFLICT);
    Live stored = liveRepository.findByLiveUuid(live.getLiveUuid()).orElseThrow();
    assertThat(stored.isChatEnabled()).isFalse();
    assertThat(stored.getVersion()).isEqualTo(live.getVersion() + saved);
  }

  private Live saveWaitingLive() {
    LocalDateTime now = LocalDateTime.now();
    Live live = Live.create(UUID.randomUUID(), UUID.randomUUID(), LiveCategory.FASHION, 1L,
        "겨울 니트", null, now.plusHours(1), now.plusHours(2), now);
    liveRepository.save(live);
    return liveRepository.findByLiveUuid(live.getLiveUuid()).orElseThrow();
  }

  private List<ErrorCode> runConcurrently(Supplier<?> action) throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
    CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<ErrorCode>> futures = new ArrayList<>();
    for (int i = 0; i < REQUEST_COUNT; i++) {
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return attempt(action);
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

  private ErrorCode attempt(Supplier<?> action) {
    try {
      action.get();
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }
}

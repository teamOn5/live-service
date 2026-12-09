package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.ErrorCode;
import com.teamon5.livepick.live.application.dto.LiveUpdateCommand;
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
import java.util.function.IntConsumer;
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
class LiveUpdateConcurrencyTest {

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
  void 같은_버전으로_라이브를_동시에_수정하면_하나만_저장되고_나머지는_409() throws Exception {
    Live live = saveWaitingLive();
    Long version = liveRepository.findByLiveUuid(live.getLiveUuid()).get().getVersion();

    List<ErrorCode> results = runConcurrently(index -> service.update(
        command(live, version, "제목 " + index), null, null));

    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .containsOnly(LiveErrorCode.LIVE_VERSION_CONFLICT);
    Live saved = liveRepository.findByLiveUuid(live.getLiveUuid()).get();
    assertThat(saved.getVersion()).isEqualTo(version + 1);
    assertThat(saved.getTitle()).startsWith("제목 ");
  }

  private Live saveWaitingLive() {
    LocalDateTime now = LocalDateTime.now();
    Live live = Live.create(UUID.randomUUID(), UUID.randomUUID(), LiveCategory.FASHION, 1L,
        "겨울 니트", null, now.plusHours(1), now.plusHours(2), now);
    liveRepository.save(live);
    return live;
  }

  private LiveUpdateCommand command(Live live, Long version, String title) {
    return new LiveUpdateCommand(live.getShopId(), UUID.randomUUID(), live.getLiveUuid(),
        version, title, null, null, null, null, null);
  }

  private List<ErrorCode> runConcurrently(IntConsumer action) throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
    CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<ErrorCode>> futures = new ArrayList<>();
    for (int i = 0; i < REQUEST_COUNT; i++) {
      int index = i;
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return attempt(action, index);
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

  private ErrorCode attempt(IntConsumer action, int index) {
    try {
      action.accept(index);
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }
}

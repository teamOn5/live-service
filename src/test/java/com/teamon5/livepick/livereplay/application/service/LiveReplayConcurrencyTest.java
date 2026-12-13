package com.teamon5.livepick.livereplay.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import com.teamon5.livepick.livereplay.infrastructure.mysql.repository.LiveReplayJpaRepository;
import com.teamon5.livepick.livereplay.infrastructure.mysql.repository.RecordingSegmentJpaRepository;
import com.teamon5.livepick.livereplay.infrastructure.repository.LiveReplayRepositoryImpl;
import com.teamon5.livepick.livereplay.infrastructure.repository.RecordingSegmentRepositoryImpl;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
@Import({LiveReplayServiceImpl.class, LiveReplayRepositoryImpl.class,
    RecordingSegmentRepositoryImpl.class})
class LiveReplayConcurrencyTest {

  private static final int REQUEST_COUNT = 10;

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Autowired
  private LiveReplayService service;

  @Autowired
  private LiveReplayJpaRepository liveReplayJpaRepository;

  @Autowired
  private RecordingSegmentJpaRepository recordingSegmentJpaRepository;

  @MockitoBean
  private LiveStreamService liveStreamService;

  @AfterEach
  void tearDown() {
    recordingSegmentJpaRepository.deleteAll();
    liveReplayJpaRepository.deleteAll();
  }

  @Test
  void 같은_방송의_서로_다른_녹화_파일이_동시에_들어와도_다시보기는_1건이고_파일은_모두_기록된다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    when(liveStreamService.findLiveUuidByStreamKey(anyString(), anyString())).thenReturn(liveUuid);

    List<ReplayStatus> statuses = acceptConcurrently(i -> "/var/rec/sk_abc-" + i + ".flv");

    assertThat(liveReplayJpaRepository.count()).isEqualTo(1);
    assertThat(recordingSegmentJpaRepository.count()).isEqualTo(REQUEST_COUNT);
    assertThat(statuses).containsOnly(ReplayStatus.PROCESSING);
  }

  @Test
  void 같은_녹화_파일이_동시에_여러_번_들어와도_한_번만_기록된다() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    when(liveStreamService.findLiveUuidByStreamKey(anyString(), anyString())).thenReturn(liveUuid);

    List<ReplayStatus> statuses = acceptConcurrently(i -> "/var/rec/sk_abc-same.flv");

    assertThat(liveReplayJpaRepository.count()).isEqualTo(1);
    assertThat(recordingSegmentJpaRepository.count()).isEqualTo(1);
    assertThat(statuses).containsOnly(ReplayStatus.PROCESSING);
  }

  private List<ReplayStatus> acceptConcurrently(IntFunction<String> pathOf)
      throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
    CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<ReplayStatus>> futures = new ArrayList<>();
    for (int i = 0; i < REQUEST_COUNT; i++) {
      String path = pathOf.apply(i);
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return service.acceptRecording("token", "sk_abc", path).replayStatus();
      }));
    }
    ready.await();
    start.countDown();

    List<ReplayStatus> results = new ArrayList<>();
    for (Future<ReplayStatus> future : futures) {
      results.add(future.get(30, TimeUnit.SECONDS));
    }
    executor.shutdown();
    return results;
  }
}

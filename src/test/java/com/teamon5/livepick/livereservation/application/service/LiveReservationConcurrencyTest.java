package com.teamon5.livepick.livereservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.ErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.livereservation.domain.exception.LiveReservationErrorCode;
import com.teamon5.livepick.livereservation.infrastructure.mysql.repository.LiveReservationJpaRepository;
import com.teamon5.livepick.livereservation.infrastructure.repository.LiveReservationRepositoryImpl;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
@Import({LiveReservationCommandServiceImpl.class, LiveReservationRepositoryImpl.class})
class LiveReservationConcurrencyTest {

  private static final int REQUEST_COUNT = 10;

  @Container
  @ServiceConnection
  static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Autowired
  private LiveReservationCommandService service;

  @Autowired
  private LiveReservationJpaRepository jpaRepository;

  @MockitoBean
  private LiveQueryService liveQueryService;

  @AfterEach
  void tearDown() {
    jpaRepository.deleteAll();
  }

  @Test
  void 같은_사용자가_동시에_예약을_보내면_1건만_저장되고_나머지는_409() throws Exception {
    UUID liveUuid = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(liveQueryService.isWaiting(liveUuid)).thenReturn(true);

    List<ErrorCode> results = reserveConcurrently(liveUuid, userId);

    assertThat(jpaRepository.count()).isEqualTo(1);
    assertThat(results).filteredOn(Objects::isNull).hasSize(1);
    assertThat(results).filteredOn(Objects::nonNull)
        .hasSize(REQUEST_COUNT - 1)
        .containsOnly(LiveReservationErrorCode.ALREADY_RESERVED);
  }

  private List<ErrorCode> reserveConcurrently(UUID liveUuid, UUID userId) throws Exception {
    ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);
    CountDownLatch ready = new CountDownLatch(REQUEST_COUNT);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<ErrorCode>> futures = new ArrayList<>();
    for (int i = 0; i < REQUEST_COUNT; i++) {
      futures.add(executor.submit(() -> {
        ready.countDown();
        start.await();
        return reserve(liveUuid, userId);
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

  private ErrorCode reserve(UUID liveUuid, UUID userId) {
    try {
      service.reserve(liveUuid, userId);
      return null;
    } catch (BusinessException e) {
      return e.getErrorCode();
    }
  }
}

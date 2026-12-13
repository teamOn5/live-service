package com.teamon5.livepick.liveview.infrastructure.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewerOutboxEntity;
import com.teamon5.livepick.liveview.infrastructure.mysql.mapper.LiveViewerOutboxEntityMapper;
import com.teamon5.livepick.liveview.infrastructure.mysql.repository.LiveViewerOutboxJpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

class LiveViewerOutboxRepositoryImplTest {

  private final LiveViewerOutboxJpaRepository jpaRepository =
      mock(LiveViewerOutboxJpaRepository.class);
  private final LiveViewerOutboxRepositoryImpl repository =
      new LiveViewerOutboxRepositoryImpl(jpaRepository);

  @Test
  void 저장하면_생성된_ID를_담은_도메인_모델을_돌려준다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());
    LiveViewerOutboxEntity saved = LiveViewerOutboxEntityMapper.toEntity(outbox);
    when(jpaRepository.save(any(LiveViewerOutboxEntity.class))).thenReturn(saved);

    LiveViewerOutbox result = repository.save(outbox);

    assertThat(result.getEventId()).isEqualTo(outbox.getEventId());
    assertThat(result.getStatus()).isEqualTo(OutboxStatus.PENDING);
  }

  @Test
  void 준비된_행을_오래된_순서로_최대_개수만큼_읽는다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());
    outbox.markReady(UUID.randomUUID());
    when(jpaRepository.findByStatusOrderByIdAsc(OutboxStatus.READY, PageRequest.of(0, 100)))
        .thenReturn(List.of(LiveViewerOutboxEntityMapper.toEntity(outbox)));

    List<LiveViewerOutbox> result = repository.findReady(100);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getSessionId()).isEqualTo(outbox.getSessionId());
  }
}

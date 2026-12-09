package com.teamon5.livepick.liveview.infrastructure.mysql.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewerOutboxEntity;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewerOutboxEntityMapperTest {

  @Test
  void 도메인_모델을_엔티티로_바꾸고_다시_도메인으로_되돌린다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.parse("2026-12-08T10:00:00Z"));
    outbox.markReady(UUID.randomUUID());

    LiveViewerOutboxEntity entity = LiveViewerOutboxEntityMapper.toEntity(outbox);
    LiveViewerOutbox restored = LiveViewerOutboxEntityMapper.toDomain(entity);

    assertThat(restored.getEventId()).isEqualTo(outbox.getEventId());
    assertThat(restored.getLiveUuid()).isEqualTo(outbox.getLiveUuid());
    assertThat(restored.getUserId()).isEqualTo(outbox.getUserId());
    assertThat(restored.getDeviceId()).isEqualTo("device-1");
    assertThat(restored.getOccurredAt()).isEqualTo(outbox.getOccurredAt());
    assertThat(restored.getSessionId()).isEqualTo(outbox.getSessionId());
    assertThat(restored.getStatus()).isEqualTo(OutboxStatus.READY);
  }
}

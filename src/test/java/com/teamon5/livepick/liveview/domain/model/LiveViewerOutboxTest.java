package com.teamon5.livepick.liveview.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewerOutboxTest {

  @Test
  void 대기_행은_PENDING이고_세션이_없다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
    assertThat(outbox.getSessionId()).isNull();
    assertThat(outbox.getEventId()).isNotNull();
  }

  @Test
  void 세션이_정해지면_READY가_된다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());
    UUID sessionId = UUID.randomUUID();

    outbox.markReady(sessionId);

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.READY);
    assertThat(outbox.getSessionId()).isEqualTo(sessionId);
  }

  @Test
  void 발행되면_PUBLISHED가_된다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());
    outbox.markReady(UUID.randomUUID());

    outbox.markPublished();

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
  }
}

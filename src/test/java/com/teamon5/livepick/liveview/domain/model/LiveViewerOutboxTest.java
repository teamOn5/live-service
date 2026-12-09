package com.teamon5.livepick.liveview.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.liveview.domain.enums.LiveLeftReason;
import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewerOutboxTest {

  @Test
  void 입장_행은_PENDING이고_세션이_없고_입장_이벤트_타입이다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
    assertThat(outbox.getSessionId()).isNull();
    assertThat(outbox.getEventId()).isNotNull();
    assertThat(outbox.getEventType()).isEqualTo(LiveEventType.ENTERED);
  }

  @Test
  void 퇴장_행은_PENDING이고_퇴장_사유와_퇴장_이벤트_타입을_가진다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pendingLeft(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", LiveLeftReason.USER_EXIT, Instant.now());

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PENDING);
    assertThat(outbox.getEventType()).isEqualTo(LiveEventType.LEFT);
    assertThat(outbox.getLeaveReason()).isEqualTo(LiveLeftReason.USER_EXIT);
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
  void 대상이_없으면_SKIPPED가_된다() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pendingLeft(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", LiveLeftReason.USER_EXIT, Instant.now());

    outbox.markSkipped();

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.SKIPPED);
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

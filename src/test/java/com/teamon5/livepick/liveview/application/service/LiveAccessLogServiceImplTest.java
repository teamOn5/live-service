package com.teamon5.livepick.liveview.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.msa.common.event.live.LiveEnteredEvent;
import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.repository.LiveAccessLogRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LiveAccessLogServiceImplTest {

  private final LiveAccessLogRepository liveAccessLogRepository =
      mock(LiveAccessLogRepository.class);
  private final LiveAccessLogServiceImpl service =
      new LiveAccessLogServiceImpl(liveAccessLogRepository);

  @Test
  void 입장_이벤트는_ENTER_접속_로그로_기록한다() {
    UUID liveId = UUID.randomUUID();
    UUID sessionId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    Instant occurredAt = Instant.parse("2026-12-08T10:00:00Z");
    LiveEnteredEvent event = new LiveEnteredEvent(liveId, sessionId, userId, "device-1");

    service.recordEntered("event-1", event, occurredAt);

    ArgumentCaptor<LiveAccessLog> captor = ArgumentCaptor.forClass(LiveAccessLog.class);
    verify(liveAccessLogRepository).append(captor.capture());
    LiveAccessLog log = captor.getValue();
    assertThat(log.eventId()).isEqualTo("event-1");
    assertThat(log.liveUuid()).isEqualTo(liveId);
    assertThat(log.userUuid()).isEqualTo(userId);
    assertThat(log.sessionUuid()).isEqualTo(sessionId);
    assertThat(log.action()).isEqualTo(AccessAction.ENTER);
    assertThat(log.occurredAt()).isEqualTo(occurredAt);
  }
}

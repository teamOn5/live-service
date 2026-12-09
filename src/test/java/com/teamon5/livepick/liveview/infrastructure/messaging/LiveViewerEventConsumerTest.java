package com.teamon5.livepick.liveview.infrastructure.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveLeftEvent;
import com.teamon5.livepick.liveview.application.service.LiveAccessLogService;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveViewerEventConsumerTest {

  private final LiveAccessLogService liveAccessLogService = mock(LiveAccessLogService.class);
  private final LiveViewerEventConsumer consumer =
      new LiveViewerEventConsumer(liveAccessLogService);

  @Test
  void 입장_이벤트를_받으면_접속_로그를_기록한다() {
    LiveEnteredEvent event =
        new LiveEnteredEvent(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "device-1");
    String message = EventJson.toJson(EventEnvelope.of(event));

    consumer.consume(message);

    verify(liveAccessLogService).recordEntered(eq(EventJson.readEventId(message)), eq(event),
        any());
  }

  @Test
  void 입장이_아닌_이벤트는_무시한다() {
    LiveLeftEvent event = new LiveLeftEvent(UUID.randomUUID(), UUID.randomUUID(),
        UUID.randomUUID(), "device-1", "USER_EXIT");

    consumer.consume(EventJson.toJson(EventEnvelope.of(event)));

    verify(liveAccessLogService, never()).recordEntered(any(), any(), any());
  }
}

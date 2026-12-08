package com.teamon5.livepick.liveview.infrastructure.messaging;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.liveview.application.service.LiveAccessLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveViewerEventConsumer {

  private final LiveAccessLogService liveAccessLogService;

  @KafkaListener(topics = EventTopics.LIVE_EVENTS)
  public void consume(String message) {
    if (!LiveEventType.ENTERED.equals(EventJson.readEventType(message))) {
      return;
    }
    EventEnvelope<LiveEnteredEvent> envelope =
        EventJson.fromJson(message, LiveEnteredEvent.class);
    liveAccessLogService.recordEntered(envelope.eventId(), envelope.payload(),
        envelope.occurredAt());
  }
}

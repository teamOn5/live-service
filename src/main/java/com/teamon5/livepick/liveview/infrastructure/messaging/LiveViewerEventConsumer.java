package com.teamon5.livepick.liveview.infrastructure.messaging;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveEventType;
import com.msa.common.event.live.LiveLeftEvent;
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
    String eventType = EventJson.readEventType(message);
    if (LiveEventType.ENTERED.equals(eventType)) {
      recordEntered(message);
    } else if (LiveEventType.LEFT.equals(eventType)) {
      recordLeft(message);
    }
  }

  private void recordEntered(String message) {
    EventEnvelope<LiveEnteredEvent> envelope =
        EventJson.fromJson(message, LiveEnteredEvent.class);
    liveAccessLogService.recordEntered(envelope.eventId(), envelope.payload(),
        envelope.occurredAt());
  }

  private void recordLeft(String message) {
    EventEnvelope<LiveLeftEvent> envelope = EventJson.fromJson(message, LiveLeftEvent.class);
    liveAccessLogService.recordLeft(envelope.eventId(), envelope.payload(),
        envelope.occurredAt());
  }
}

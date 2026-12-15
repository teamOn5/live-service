package com.teamon5.livepick.live.infrastructure.messaging;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveCanceledEvent;
import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveEventType;
import com.msa.common.event.live.LiveStartedEvent;
import com.teamon5.livepick.live.application.service.LiveReadSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

// 시청자 기록 컨슈머와 같은 토픽을 받지만 별도 그룹이라서 모든 이벤트를 각각 받는다.
@Component
@RequiredArgsConstructor
public class LiveReadModelConsumer {

  private final LiveReadSyncService liveReadSyncService;

  @KafkaListener(topics = EventTopics.LIVE_EVENTS, groupId = "live-service-read")
  public void consume(String message) {
    String eventType = EventJson.readEventType(message);
    if (LiveEventType.CREATED.equals(eventType)) {
      EventEnvelope<LiveCreatedEvent> envelope =
          EventJson.fromJson(message, LiveCreatedEvent.class);
      liveReadSyncService.applyCreated(envelope.payload(), envelope.eventId(),
          envelope.occurredAt());
    } else if (LiveEventType.STARTED.equals(eventType)) {
      EventEnvelope<LiveStartedEvent> envelope =
          EventJson.fromJson(message, LiveStartedEvent.class);
      liveReadSyncService.applyStarted(envelope.payload(), envelope.eventId(),
          envelope.occurredAt());
    } else if (LiveEventType.ENDED.equals(eventType)) {
      EventEnvelope<LiveEndedEvent> envelope = EventJson.fromJson(message, LiveEndedEvent.class);
      liveReadSyncService.applyEnded(envelope.payload(), envelope.eventId(),
          envelope.occurredAt());
    } else if (LiveEventType.CANCELED.equals(eventType)) {
      EventEnvelope<LiveCanceledEvent> envelope =
          EventJson.fromJson(message, LiveCanceledEvent.class);
      liveReadSyncService.applyCanceled(envelope.payload(), envelope.eventId(),
          envelope.occurredAt());
    }
  }
}

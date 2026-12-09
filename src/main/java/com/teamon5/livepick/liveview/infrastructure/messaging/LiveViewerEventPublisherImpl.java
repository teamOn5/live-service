package com.teamon5.livepick.liveview.infrastructure.messaging;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveEnteredEvent;
import com.teamon5.livepick.liveview.application.client.LiveViewerEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveViewerEventPublisherImpl implements LiveViewerEventPublisher {

  private final KafkaTemplate<String, String> kafkaTemplate;

  @Override
  public void publishEntered(LiveEnteredEvent event) {
    EventEnvelope<LiveEnteredEvent> envelope = EventEnvelope.of(event);
    kafkaTemplate.send(EventTopics.LIVE_EVENTS, envelope.kafkaKey(), EventJson.toJson(envelope));
  }
}

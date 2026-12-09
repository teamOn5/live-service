package com.teamon5.livepick.liveview.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveEventType;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

@SuppressWarnings("unchecked")
class LiveViewerEventPublisherImplTest {

  private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
  private final LiveViewerEventPublisherImpl publisher =
      new LiveViewerEventPublisherImpl(kafkaTemplate);

  @Test
  void 입장_이벤트를_live_events_토픽에_LiveEntered_봉투로_보낸다() {
    LiveEnteredEvent event =
        new LiveEnteredEvent(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "device-1");

    publisher.publishEntered(event);

    ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
    verify(kafkaTemplate).send(eq("live.events"), eq(EventEnvelope.of(event).kafkaKey()),
        message.capture());
    assertThat(EventJson.readEventType(message.getValue()))
        .isEqualTo(LiveEventType.ENTERED);
    assertThat(EventJson.fromJson(message.getValue(), LiveEnteredEvent.class).payload())
        .isEqualTo(event);
  }
}

package com.teamon5.livepick.liveview.infrastructure.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.event.EventJson;
import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

@SuppressWarnings("unchecked")
class LiveViewerOutboxRelayTest {

  private final LiveViewerOutboxRepository repository = mock(LiveViewerOutboxRepository.class);
  private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
  private final LiveViewerOutboxRelay relay = new LiveViewerOutboxRelay(repository, kafkaTemplate);

  private LiveViewerOutbox readyOutbox() {
    LiveViewerOutbox outbox = LiveViewerOutbox.pending(UUID.randomUUID(), UUID.randomUUID(),
        "device-1", Instant.now());
    outbox.markReady(UUID.randomUUID());
    return outbox;
  }

  @Test
  void 준비된_행을_live_events로_LiveEntered_메시지로_보내고_발행_완료로_바꾼다() {
    LiveViewerOutbox outbox = readyOutbox();
    when(repository.findReady(100)).thenReturn(List.of(outbox));
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.completedFuture(null));

    relay.relay();

    ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
    verify(kafkaTemplate).send(eq("live.events"), anyString(), message.capture());
    assertThat(EventJson.readEventType(message.getValue())).isEqualTo(LiveEventType.ENTERED);
    assertThat(EventJson.readEventId(message.getValue()))
        .isEqualTo(outbox.getEventId().toString());
    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
    verify(repository).save(outbox);
  }

  @Test
  void 전송이_실패하면_발행_완료로_바꾸지_않고_다음_주기에_다시_보낸다() {
    LiveViewerOutbox outbox = readyOutbox();
    when(repository.findReady(100)).thenReturn(List.of(outbox));
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

    relay.relay();

    assertThat(outbox.getStatus()).isEqualTo(OutboxStatus.READY);
    verify(repository, never()).save(any());
  }

  @Test
  void 보낼_행이_없으면_아무것도_보내지_않는다() {
    when(repository.findReady(100)).thenReturn(List.of());

    relay.relay();

    verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
  }
}

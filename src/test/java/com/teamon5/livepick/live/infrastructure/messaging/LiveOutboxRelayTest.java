package com.teamon5.livepick.live.infrastructure.messaging;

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
import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import com.teamon5.livepick.live.domain.model.LiveOutbox;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

@SuppressWarnings("unchecked")
class LiveOutboxRelayTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2099, 11, 30, 19, 0);

  private final LiveOutboxRepository repository = mock(LiveOutboxRepository.class);
  private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
  private final LiveOutboxRelay relay = new LiveOutboxRelay(repository, kafkaTemplate);

  private LiveOutbox readyCanceledOutbox() {
    return LiveOutbox.canceled(UUID.randomUUID(), UUID.randomUUID(), "겨울 니트",
        NOW.plusHours(1), "SELLER_CANCELED", NOW);
  }

  @Test
  void 준비된_취소_행을_live_events로_LiveCanceled_메시지로_보내고_발행_완료로_바꾼다() {
    LiveOutbox outbox = readyCanceledOutbox();
    when(repository.findReady(100)).thenReturn(List.of(outbox));
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.completedFuture(null));

    relay.relay();

    ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
    verify(kafkaTemplate).send(eq("live.events"), anyString(), message.capture());
    assertThat(EventJson.readEventType(message.getValue())).isEqualTo(LiveEventType.CANCELED);
    assertThat(EventJson.readEventId(message.getValue()))
        .isEqualTo(outbox.getEventId().toString());
    assertThat(outbox.getStatus()).isEqualTo(LiveOutboxStatus.PUBLISHED);
    verify(repository).save(outbox);
  }

  @Test
  void 발행이_실패하면_발행_완료로_바꾸지_않고_멈춘다() {
    LiveOutbox outbox = readyCanceledOutbox();
    when(repository.findReady(100)).thenReturn(List.of(outbox));
    when(kafkaTemplate.send(anyString(), anyString(), anyString()))
        .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker down")));

    relay.relay();

    assertThat(outbox.getStatus()).isEqualTo(LiveOutboxStatus.READY);
    verify(repository, never()).save(any());
  }
}

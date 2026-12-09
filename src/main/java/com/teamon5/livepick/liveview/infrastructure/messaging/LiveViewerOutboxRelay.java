package com.teamon5.livepick.liveview.infrastructure.messaging;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveEventType;
import com.msa.common.event.live.LiveLeftEvent;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LiveViewerOutboxRelay {

  private static final int BATCH_SIZE = 100;
  private static final long SEND_TIMEOUT_SECONDS = 5;

  private final LiveViewerOutboxRepository liveViewerOutboxRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;

  @Scheduled(fixedDelay = 1000)
  public void relay() {
    for (LiveViewerOutbox outbox : liveViewerOutboxRepository.findReady(BATCH_SIZE)) {
      if (!send(outbox)) {
        // 순서를 지키려고 실패한 지점에서 멈추고, 다음 주기에 이어서 보낸다.
        return;
      }
      outbox.markPublished();
      liveViewerOutboxRepository.save(outbox);
    }
  }

  private boolean send(LiveViewerOutbox outbox) {
    EventEnvelope<?> envelope = toEnvelope(outbox);
    try {
      kafkaTemplate.send(EventTopics.LIVE_EVENTS, envelope.kafkaKey(), EventJson.toJson(envelope))
          .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    } catch (ExecutionException | TimeoutException e) {
      log.warn("라이브 시청 이벤트 발행 실패, 다음 주기에 재시도합니다. eventId={}", outbox.getEventId(), e);
      return false;
    }
  }

  private EventEnvelope<?> toEnvelope(LiveViewerOutbox outbox) {
    String eventId = outbox.getEventId().toString();
    String aggregateUuid = outbox.getLiveUuid().toString();
    if (LiveEventType.LEFT.equals(outbox.getEventType())) {
      return new EventEnvelope<>(eventId, LiveEventType.LEFT, AggregateType.LIVE, aggregateUuid,
          outbox.getOccurredAt(), new LiveLeftEvent(outbox.getLiveUuid(), outbox.getSessionId(),
          outbox.getUserId(), outbox.getDeviceId(), outbox.getLeaveReason()));
    }
    return new EventEnvelope<>(eventId, LiveEventType.ENTERED, AggregateType.LIVE, aggregateUuid,
        outbox.getOccurredAt(), new LiveEnteredEvent(outbox.getLiveUuid(), outbox.getSessionId(),
        outbox.getUserId(), outbox.getDeviceId()));
  }
}

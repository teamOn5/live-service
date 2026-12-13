package com.teamon5.livepick.live.infrastructure.messaging;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;
import com.msa.common.event.EventTopics;
import com.msa.common.event.live.LiveCanceledEvent;
import com.msa.common.event.live.LiveEventType;
import com.teamon5.livepick.live.domain.model.LiveOutbox;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import java.time.ZoneId;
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
public class LiveOutboxRelay {

  private static final int BATCH_SIZE = 100;
  private static final long SEND_TIMEOUT_SECONDS = 5;
  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveOutboxRepository liveOutboxRepository;
  private final KafkaTemplate<String, String> kafkaTemplate;

  @Scheduled(fixedDelay = 1000)
  public void relay() {
    for (LiveOutbox outbox : liveOutboxRepository.findReady(BATCH_SIZE)) {
      if (!send(outbox)) {
        // 실패한 지점에서 멈추고 다음 주기에 이어서 보내 순서를 지킨다.
        return;
      }
      outbox.markPublished();
      liveOutboxRepository.save(outbox);
    }
  }

  private boolean send(LiveOutbox outbox) {
    String key = outbox.getLiveUuid().toString();
    String message = outbox.getPayload() != null ? outbox.getPayload() : toCanceledMessage(outbox);
    try {
      kafkaTemplate.send(EventTopics.LIVE_EVENTS, key, message)
          .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    } catch (ExecutionException | TimeoutException e) {
      log.warn("라이브 이벤트 발행 실패, 다음 주기에 재시도합니다. eventId={}", outbox.getEventId(), e);
      return false;
    }
  }

  private String toCanceledMessage(LiveOutbox outbox) {
    EventEnvelope<LiveCanceledEvent> envelope = new EventEnvelope<>(
        outbox.getEventId().toString(), LiveEventType.CANCELED,
        AggregateType.LIVE, outbox.getLiveUuid().toString(),
        outbox.getOccurredAt().atZone(LIVE_ZONE).toInstant(),
        new LiveCanceledEvent(outbox.getLiveUuid(), outbox.getShopUuid(), outbox.getTitle(),
            outbox.getScheduledStartAt(), outbox.getReason()));
    return EventJson.toJson(envelope);
  }
}

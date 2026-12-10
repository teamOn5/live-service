package com.teamon5.livepick.live.application.service;

import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveStartedEvent;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LiveReadSyncServiceImpl implements LiveReadSyncService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveReadRepository liveReadRepository;
  private final String playbackBaseUrl;

  public LiveReadSyncServiceImpl(LiveReadRepository liveReadRepository,
      @Value("${live.stream.playback-url}") String playbackBaseUrl) {
    this.liveReadRepository = liveReadRepository;
    this.playbackBaseUrl = playbackBaseUrl;
  }

  // 시작·종료는 읽기 모델이 있을 때만 상태를 바꾼다. 생성 이벤트가 없던 방송은 건드리지 않는다.
  @Override
  public void applyStarted(LiveStartedEvent event, String eventId, Instant occurredAt) {
    liveReadRepository.findById(event.liveUuid()).ifPresent(live -> liveReadRepository.save(
        live.started(toInstant(event.actualStartAt()), eventId, occurredAt)));
  }

  @Override
  public void applyEnded(LiveEndedEvent event, String eventId, Instant occurredAt) {
    liveReadRepository.findById(event.liveUuid()).ifPresent(live -> liveReadRepository.save(
        live.ended(LiveEndReason.valueOf(event.reason()), toInstant(event.endedAt()), eventId,
            occurredAt)));
  }

  // 생성 이벤트는 같은 방송에 한 번만 반영한다. 이미 있으면 재전송이므로 건너뛴다.
  // 재생 주소는 송출 정보를 만들 때와 같은 규칙으로 계산해서, 시작 전에도 값이 채워진다.
  @Override
  public void applyCreated(LiveCreatedEvent event, String eventId, Instant occurredAt) {
    if (liveReadRepository.findById(event.liveUuid()).isPresent()) {
      return;
    }
    liveReadRepository.save(toCreatedModel(event, eventId, occurredAt));
  }

  // 쇼핑몰 이름·상품 상세·쿠폰 상세·호스트 사진은 이 이벤트에 없으므로 비워 둔다.
  // 나중에 내부 호출로 채운다.
  private LiveReadModel toCreatedModel(LiveCreatedEvent event, String eventId,
      Instant occurredAt) {
    return new LiveReadModel(
        event.liveUuid(),
        LiveStatus.CREATED,
        null,
        null,
        event.title(),
        event.description(),
        null,
        LiveCategory.valueOf(event.category()),
        event.hashtags() == null ? List.of() : List.copyOf(event.hashtags()),
        toInstant(event.scheduledStartAt()),
        toInstant(event.scheduledEndAt()),
        null,
        null,
        null,
        null,
        new Shop(event.shopUuid(), null, null, ShopStatus.ACTIVE),
        List.of(),
        List.of(),
        List.of(),
        false,
        false,
        null,
        playbackBaseUrl + "/" + event.liveUuid() + ".m3u8",
        null,
        null,
        null,
        0L,
        0L,
        false,
        0L,
        eventId,
        occurredAt,
        occurredAt);
  }

  private static Instant toInstant(LocalDateTime dateTime) {
    return dateTime == null ? null : dateTime.atZone(LIVE_ZONE).toInstant();
  }
}

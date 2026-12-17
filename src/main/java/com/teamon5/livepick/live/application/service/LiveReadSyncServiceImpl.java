package com.teamon5.livepick.live.application.service;

import com.msa.common.event.live.LiveCanceledEvent;
import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveProduct;
import com.msa.common.event.live.LiveStartedEvent;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveCancelReason;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Product;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LiveReadSyncServiceImpl implements LiveReadSyncService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveReadRepository liveReadRepository;
  private final LiveReadEnrichmentService liveReadEnrichmentService;
  private final String playbackBaseUrl;

  public LiveReadSyncServiceImpl(LiveReadRepository liveReadRepository,
      LiveReadEnrichmentService liveReadEnrichmentService,
      @Value("${live.stream.playback-url}") String playbackBaseUrl) {
    this.liveReadRepository = liveReadRepository;
    this.liveReadEnrichmentService = liveReadEnrichmentService;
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

  // 취소는 읽기 모델이 있을 때만 상태를 바꾼다. 취소 사유와 시각을 함께 남긴다.
  @Override
  public void applyCanceled(LiveCanceledEvent event, String eventId, Instant occurredAt) {
    liveReadRepository.findById(event.liveUuid()).ifPresent(live -> liveReadRepository.save(
        live.canceled(LiveCancelReason.valueOf(event.reason()), occurredAt, eventId,
            occurredAt)));
  }

  // 생성 이벤트는 같은 방송에 한 번만 반영한다. 이미 있으면 재전송이므로 건너뛴다.
  // 쇼핑몰·쿠폰 상세는 이 자리에서 내부 호출로 바로 채운다. 실패하면 PENDING으로 저장하고 스케줄러가 재시도한다.
  // 재생 주소는 송출 정보를 만들 때와 같은 규칙으로 계산해서, 시작 전에도 값이 채워진다.
  @Override
  public void applyCreated(LiveCreatedEvent event, String eventId, Instant occurredAt) {
    if (liveReadRepository.findById(event.liveUuid()).isPresent()) {
      return;
    }
    LiveReadModel created = toCreatedModel(event, eventId, occurredAt);
    liveReadRepository.save(liveReadEnrichmentService.enrich(created));
  }

  // 쇼핑몰 이름·상품 상세·쿠폰 상세·호스트 사진은 이 이벤트에 없다. 상품과 쿠폰은 ID만 담은 자리표시자로 두고,
  // 보강이 끝나면 상세로 바꾼다. 호스트 사진은 아직 채우지 않는다.
  private LiveReadModel toCreatedModel(LiveCreatedEvent event, String eventId,
      Instant occurredAt) {
    List<LiveProduct> products = event.products() == null ? List.of() : event.products();
    List<Product> productPlaceholders = IntStream.range(0, products.size())
        .mapToObj(i -> new Product(products.get(i).productUuid(),
            products.get(i).productOptionUuid(), null, null, null, 0L, 0, 0L, i))
        .toList();
    List<Coupon> couponPlaceholders = event.couponUuids() == null ? List.of()
        : event.couponUuids().stream()
            .map(couponUuid -> new Coupon(couponUuid, null, null, 0L, null, 0L, null, 0, false,
                null))
            .toList();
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
        event.hosts() == null ? List.of() : event.hosts().stream()
            .map(host -> new LiveReadModel.Host(host.nickname(), null, host.displayOrder()))
            .toList(),
        productPlaceholders,
        couponPlaceholders,
        !couponPlaceholders.isEmpty(),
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
        occurredAt,
        EnrichmentStatus.PENDING,
        0);
  }

  private static Instant toInstant(LocalDateTime dateTime) {
    return dateTime == null ? null : dateTime.atZone(LIVE_ZONE).toInstant();
  }
  @Override
  public void applyReady(java.util.UUID liveUuid, Instant occurredAt) {
    liveReadRepository.findById(liveUuid)
        .ifPresent(model -> liveReadRepository.save(model.ready(occurredAt)));
  }
}

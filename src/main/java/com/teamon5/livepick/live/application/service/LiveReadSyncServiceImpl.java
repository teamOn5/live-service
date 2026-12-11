package com.teamon5.livepick.live.application.service;

import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveStartedEvent;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveEndReason;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Coupon;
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
  private final LiveReadEnrichmentService liveReadEnrichmentService;
  private final String playbackBaseUrl;

  public LiveReadSyncServiceImpl(LiveReadRepository liveReadRepository,
      LiveReadEnrichmentService liveReadEnrichmentService,
      @Value("${live.stream.playback-url}") String playbackBaseUrl) {
    this.liveReadRepository = liveReadRepository;
    this.liveReadEnrichmentService = liveReadEnrichmentService;
    this.playbackBaseUrl = playbackBaseUrl;
  }

  // ?쒖옉쨌醫낅즺???쎄린 紐⑤뜽???덉쓣 ?뚮쭔 ?곹깭瑜?諛붽씔?? ?앹꽦 ?대깽?멸? ?녿뜕 諛⑹넚? 嫄대뱶由ъ? ?딅뒗??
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

  // ?앹꽦 ?대깽?몃뒗 媛숈? 諛⑹넚????踰덈쭔 諛섏쁺?쒕떎. ?대? ?덉쑝硫??ъ쟾?≪씠誘濡?嫄대꼫?대떎.
  // ?쇳븨紐걔룹퓼???곸꽭?????먮━?먯꽌 ?대? ?몄텧濡?諛붾줈 梨꾩슫?? ?ㅽ뙣?섎㈃ PENDING?쇰줈 ??ν븯怨??ㅼ?以꾨윭媛 ?ъ떆?꾪븳??
  // ?ъ깮 二쇱냼???≪텧 ?뺣낫瑜?留뚮뱾 ?뚯? 媛숈? 洹쒖튃?쇰줈 怨꾩궛?댁꽌, ?쒖옉 ?꾩뿉??媛믪씠 梨꾩썙吏꾨떎.
  @Override
  public void applyCreated(LiveCreatedEvent event, String eventId, Instant occurredAt) {
    if (liveReadRepository.findById(event.liveUuid()).isPresent()) {
      return;
    }
    LiveReadModel created = toCreatedModel(event, eventId, occurredAt);
    liveReadRepository.save(liveReadEnrichmentService.enrich(created));
  }

  // ?쇳븨紐??대쫫쨌?곹뭹 ?곸꽭쨌荑좏룿 ?곸꽭쨌?몄뒪???ъ쭊? ???대깽?몄뿉 ?녿떎. ?곹뭹怨?荑좏룿? ID留??댁? ?먮━?쒖떆?먮줈 ?먭퀬,
  // 蹂닿컯???앸굹硫??곸꽭濡?諛붽씔?? ?몄뒪???ъ쭊? ?꾩쭅 梨꾩슦吏 ?딅뒗??
  private LiveReadModel toCreatedModel(LiveCreatedEvent event, String eventId,
      Instant occurredAt) {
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
        List.of(),
        List.of(),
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
}

package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.event.live.LiveCreatedEvent;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.stubbing.Answer;

class LiveReadSyncServiceImplTest {

  private static final UUID LIVE_ID = UUID.randomUUID();
  private static final String PLAYBACK_BASE = "http://localhost:8088/hls";

  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final LiveReadEnrichmentService liveReadEnrichmentService =
      mock(LiveReadEnrichmentService.class);
  private final LiveReadSyncServiceImpl service =
      new LiveReadSyncServiceImpl(liveReadRepository, liveReadEnrichmentService, PLAYBACK_BASE);

  @Test
  void 생성_이벤트를_받으면_시작_전에도_재생_주소와_CREATED_상태로_읽기_모델을_만든다() {
    when(liveReadRepository.findById(LIVE_ID)).thenReturn(Optional.empty());
    when(liveReadEnrichmentService.enrich(any())).thenAnswer(passThrough());
    ArgumentCaptor<LiveReadModel> captor = ArgumentCaptor.forClass(LiveReadModel.class);

    service.applyCreated(createdEvent(), "event-1", Instant.parse("2026-12-10T00:00:00Z"));

    verify(liveReadRepository).save(captor.capture());
    LiveReadModel saved = captor.getValue();
    assertThat(saved.liveUuid()).isEqualTo(LIVE_ID);
    assertThat(saved.status()).isEqualTo(LiveStatus.CREATED);
    assertThat(saved.playbackUrl()).isEqualTo(PLAYBACK_BASE + "/" + LIVE_ID + ".m3u8");
    assertThat(saved.lastEventId()).isEqualTo("event-1");
    assertThat(saved.hashtags()).containsExactly("테스트");
  }

  @Test
  void 생성_이벤트의_쿠폰_ID는_보강_전_자리표시자로_두고_보강한_결과를_저장한다() {
    when(liveReadRepository.findById(LIVE_ID)).thenReturn(Optional.empty());
    when(liveReadEnrichmentService.enrich(any())).thenAnswer(passThrough());
    UUID couponId = UUID.randomUUID();
    ArgumentCaptor<LiveReadModel> captor = ArgumentCaptor.forClass(LiveReadModel.class);

    service.applyCreated(createdEventWithCoupon(couponId), "event-1", Instant.now());

    verify(liveReadEnrichmentService).enrich(captor.capture());
    LiveReadModel created = captor.getValue();
    assertThat(created.coupons()).extracting(LiveReadModel.Coupon::couponUuid)
        .containsExactly(couponId);
    assertThat(created.hasCoupon()).isTrue();
    assertThat(created.enrichmentStatus()).isEqualTo(EnrichmentStatus.PENDING);
    assertThat(created.enrichmentAttempts()).isZero();
  }

  @Test
  void 이미_있는_방송의_생성_이벤트는_재전송으로_보고_저장하지_않는다() {
    when(liveReadRepository.findById(LIVE_ID)).thenReturn(Optional.of(mock(LiveReadModel.class)));

    service.applyCreated(createdEvent(), "event-1", Instant.now());

    verify(liveReadRepository, never()).save(any());
  }

  private static Answer<LiveReadModel> passThrough() {
    return invocation -> invocation.getArgument(0);
  }

  private LiveCreatedEvent createdEvent() {
    return createdEventWithCoupon(null);
  }

  private LiveCreatedEvent createdEventWithCoupon(UUID couponId) {
    return new LiveCreatedEvent(LIVE_ID, UUID.randomUUID(), UUID.randomUUID(), "제목",
        "설명", null, "FASHION", LocalDateTime.of(2026, 12, 10, 10, 0),
        LocalDateTime.of(2026, 12, 10, 11, 0), List.of("테스트"), List.of(),
        couponId == null ? List.of() : List.of(couponId), List.of());
  }
}

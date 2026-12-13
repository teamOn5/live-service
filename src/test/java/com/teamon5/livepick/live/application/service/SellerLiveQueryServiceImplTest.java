package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveDetailResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerLiveQueryServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();
  private static final UUID LIVE_ID = UUID.randomUUID();

  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final LiveStreamService liveStreamService = mock(LiveStreamService.class);
  private final SellerLiveQueryService service =
      new SellerLiveQueryServiceImpl(liveReadRepository, liveStreamService,
          mock(LiveCouponService.class));

  @Test
  void 상세_조회는_같은_쇼핑몰의_라이브와_미리보기_주소를_반환한다() {
    LiveReadModel live = liveIn(SHOP_ID, LiveStatus.CREATED, false);
    when(liveReadRepository.findById(LIVE_ID)).thenReturn(Optional.of(live));
    when(liveStreamService.previewPlaybackUrl(LIVE_ID, LiveStatus.CREATED))
        .thenReturn("https://playback.livepick/preview/hls/" + LIVE_ID + ".m3u8");

    SellerLiveDetailResult result = service.getDetail(SHOP_ID, LIVE_ID);

    assertThat(result.live()).isEqualTo(live);
    assertThat(result.previewPlaybackUrl()).endsWith(LIVE_ID + ".m3u8");
  }

  @Test
  void 상세_조회는_다른_쇼핑몰의_라이브면_없는_라이브와_같은_404를_던진다() {
    when(liveReadRepository.findById(LIVE_ID))
        .thenReturn(Optional.of(liveIn(UUID.randomUUID(), LiveStatus.RUNNING, false)));

    assertThatThrownBy(() -> service.getDetail(SHOP_ID, LIVE_ID))
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 상세_조회는_삭제된_라이브면_404를_던진다() {
    when(liveReadRepository.findById(LIVE_ID))
        .thenReturn(Optional.of(liveIn(SHOP_ID, LiveStatus.TERMINATED, true)));

    assertThatThrownBy(() -> service.getDetail(SHOP_ID, LIVE_ID))
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 상세_조회는_읽기_모델이_없으면_404를_던진다() {
    when(liveReadRepository.findById(LIVE_ID)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getDetail(SHOP_ID, LIVE_ID))
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  private static LiveReadModel liveIn(UUID shopId, LiveStatus status, boolean deleted) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(LIVE_ID, status, null, null, "겨울 니트", null, null,
        null, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), null, null, null,
        new LiveReadModel.Shop(shopId, "니트공방", null, null), List.of(), List.of(), List.of(),
        false, true, null, null, null, null, null, 0L, 0L, deleted, 0L, null, now, now);
  }

  @Test
  void 조회_조건을_풀어서_저장소에_전달하고_결과를_그대로_반환한다() {
    List<LiveStatus> statuses = List.of(LiveStatus.RUNNING, LiveStatus.PAUSED);
    SellerLiveSearchCondition condition = new SellerLiveSearchCondition(SHOP_ID, statuses,
        LiveCategory.FASHION, "니트", SellerLiveSort.SCHEDULED, 1, 10);
    PageResult<LiveReadModel> lives = PageResult.of(List.of(live(LiveStatus.RUNNING)), 1, 10, 11);
    when(liveReadRepository.findSellerLives(SHOP_ID, statuses, LiveCategory.FASHION,
        "니트", SellerLiveSort.SCHEDULED, 1, 10)).thenReturn(lives);

    assertThat(service.search(condition)).isEqualTo(lives);
  }

  @Test
  void 상태별_개수_조건을_풀어서_저장소에_전달하고_결과를_그대로_반환한다() {
    SellerLiveStatusCountCondition condition =
        new SellerLiveStatusCountCondition(SHOP_ID, LiveCategory.BEAUTY, "크림");
    Map<LiveStatus, Long> counts = Map.of(LiveStatus.RUNNING, 1L, LiveStatus.CREATED, 2L);
    when(liveReadRepository.countSellerLivesByStatus(SHOP_ID, LiveCategory.BEAUTY, "크림"))
        .thenReturn(counts);

    assertThat(service.countByStatus(condition)).isEqualTo(counts);
  }

  static LiveReadModel live(LiveStatus status) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), status, null, null, "겨울 니트", null, null,
        null, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), null, null, null,
        null, List.of(), List.of(), List.of(), false, true, null, null, null, null, null, 0L,
        0L, false, 0L, null, now, now);
  }
}

package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.SellerLiveSearchCondition;
import com.teamon5.livepick.live.application.dto.SellerLiveStatusCountCondition;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.SellerLiveSort;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellerLiveQueryServiceImplTest {

  private static final UUID SHOP_ID = UUID.randomUUID();

  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final SellerLiveQueryService service =
      new SellerLiveQueryServiceImpl(liveReadRepository);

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

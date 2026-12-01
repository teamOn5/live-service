package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.mapper.LiveReadDocumentMapper;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LiveQueryServiceImplTest {

  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveReadQueryRepository liveReadQueryRepository =
      mock(LiveReadQueryRepository.class);
  private final LiveReservationQueryService liveReservationQueryService =
      mock(LiveReservationQueryService.class);
  private final LiveQueryService service =
      new LiveQueryServiceImpl(liveReadQueryRepository, liveReservationQueryService);

  @Test
  void 비로그인_전체_조회는_예약을_조회하지_않고_방송_중인_라이브만_시청자_수를_채운다() {
    LiveReadModel running = live(LiveStatus.RUNNING, 2410L);
    LiveReadModel paused = live(LiveStatus.PAUSED, 15L);
    LiveReadModel waiting = live(LiveStatus.CREATED, 99L);
    when(liveReadQueryRepository.findViewerLives(List.of(), LiveCategory.FASHION, "니트", null,
        LiveSort.LATEST, 0, 12))
        .thenReturn(PageResult.of(List.of(running, paused, waiting), 0, 12, 3));
    when(liveReadQueryRepository.countViewerLivesByStatus(LiveCategory.FASHION, "니트", null))
        .thenReturn(Map.of(LiveStatus.RUNNING, 1L, LiveStatus.CREATED, 1L));

    LiveListResult result = service.search(condition(null, LiveScope.ALL, null,
        LiveSort.LATEST));

    assertThat(result.lives().content()).extracting(LiveSummary::viewerCount)
        .containsExactly(2410L, 15L, null);
    assertThat(result.lives().content()).extracting(LiveSummary::reserved)
        .containsExactly(false, false, false);
    assertThat(result.statusCounts()).containsEntry(LiveStatus.RUNNING, 1L);
    verifyNoInteractions(liveReservationQueryService);
  }

  @Test
  void 로그인_사용자는_예약한_라이브에_예약_여부가_표시된다() {
    LiveReadModel reserved = live(LiveStatus.CREATED, 0L);
    LiveReadModel other = live(LiveStatus.CREATED, 0L);
    when(liveReservationQueryService.findReservedLiveUuids(USER_ID))
        .thenReturn(Set.of(reserved.liveUuid()));
    when(liveReadQueryRepository.findViewerLives(List.of(LiveStatus.CREATED), LiveCategory.FASHION,
        "니트", null, LiveSort.SCHEDULED, 0, 12))
        .thenReturn(PageResult.of(List.of(reserved, other), 0, 12, 2));

    LiveListResult result = service.search(condition(USER_ID, LiveScope.ALL,
        LiveStatusFilter.WAITING, LiveSort.SCHEDULED));

    assertThat(result.lives().content()).extracting(LiveSummary::reserved)
        .containsExactly(true, false);
  }

  @Test
  void 예약_범위_조회는_예약한_라이브로_목록과_개수를_좁힌다() {
    Set<UUID> reserved = Set.of(UUID.randomUUID());
    when(liveReservationQueryService.findReservedLiveUuids(USER_ID)).thenReturn(reserved);
    when(liveReadQueryRepository.findViewerLives(any(), any(), any(), any(), any(),
        any(Integer.class), any(Integer.class))).thenReturn(PageResult.of(List.of(), 0, 12, 0));

    service.search(condition(USER_ID, LiveScope.RESERVED, null, LiveSort.LATEST));

    verify(liveReadQueryRepository).findViewerLives(List.of(), LiveCategory.FASHION, "니트",
        reserved, LiveSort.LATEST, 0, 12);
    verify(liveReadQueryRepository).countViewerLivesByStatus(LiveCategory.FASHION, "니트",
        reserved);
  }

  @Test
  void 비로그인으로_예약_범위를_조회하면_401() {
    assertThatThrownBy(() -> service.search(condition(null, LiveScope.RESERVED, null,
        LiveSort.LATEST)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.UNAUTHORIZED);
  }

  @Test
  void 시작_임박순은_방송_대기_상태가_아니면_400() {
    assertThatThrownBy(() -> service.search(condition(null, LiveScope.ALL,
        LiveStatusFilter.LIVE, LiveSort.SCHEDULED)))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.SCHEDULED_SORT_REQUIRES_WAITING);
    verifyNoInteractions(liveReadQueryRepository);
  }

  @Test
  void 상세_조회는_방송_중이면_시청자_수와_예약_여부를_채운다() {
    LiveReadModel live = live(LiveStatus.RUNNING, 1532L);
    when(liveReadQueryRepository.findById(live.liveUuid()))
        .thenReturn(Optional.of(LiveReadDocumentMapper.toDocument(live)));
    when(liveReservationQueryService.isReserved(live.liveUuid(), USER_ID)).thenReturn(true);

    LiveSummary result = service.getDetail(live.liveUuid(), USER_ID);

    assertThat(result.live().liveUuid()).isEqualTo(live.liveUuid());
    assertThat(result.viewerCount()).isEqualTo(1532L);
    assertThat(result.reserved()).isTrue();
  }

  @Test
  void 상세_조회는_종료된_라이브면_시청자_수가_null이다() {
    LiveReadModel live = live(LiveStatus.TERMINATED, 1532L);
    when(liveReadQueryRepository.findById(live.liveUuid()))
        .thenReturn(Optional.of(LiveReadDocumentMapper.toDocument(live)));

    LiveSummary result = service.getDetail(live.liveUuid(), USER_ID);

    assertThat(result.viewerCount()).isNull();
    assertThat(result.reserved()).isFalse();
  }

  @Test
  void 상세_조회는_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveReadQueryRepository.findById(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getDetail(liveUuid, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 상세_조회는_삭제된_라이브면_404() {
    LiveReadModel deleted = deletedLive();
    when(liveReadQueryRepository.findById(deleted.liveUuid()))
        .thenReturn(Optional.of(LiveReadDocumentMapper.toDocument(deleted)));

    assertThatThrownBy(() -> service.getDetail(deleted.liveUuid(), USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verifyNoInteractions(liveReservationQueryService);
  }

  @Test
  void 상세_조회는_비로그인이면_401() {
    assertThatThrownBy(() -> service.getDetail(UUID.randomUUID(), null))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(CommonErrorCode.UNAUTHORIZED);
    verifyNoInteractions(liveReadQueryRepository);
  }

  private LiveSearchCondition condition(UUID userId, LiveScope scope, LiveStatusFilter status,
      LiveSort sort) {
    return new LiveSearchCondition(userId, scope, status, LiveCategory.FASHION, "니트", sort, 0,
        12);
  }

  private LiveReadModel live(LiveStatus status, long viewerCount) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), status, null, null, "겨울 니트", null, null,
        LiveCategory.FASHION, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600), null,
        null, null, null, List.of(), List.of(), List.of(), false, true, null, null, null, null,
        null, viewerCount, 0L, false, 0L, null, now, now);
  }

  private LiveReadModel deletedLive() {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.CREATED, null, null, "겨울 니트", null,
        null, LiveCategory.FASHION, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600),
        null, null, null, null, List.of(), List.of(), List.of(), false, true, null, null, null,
        null, null, 0L, 0L, true, 0L, null, now, now);
  }
}

package com.teamon5.livepick.live.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.domain.enums.EnrichmentStatus;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.model.LiveReadModel.Shop;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.livecoupon.domain.enums.DiscountType;
import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class LiveQueryServiceImplTest {

  private static final UUID USER_ID = UUID.randomUUID();

  private final LiveReadRepository liveReadRepository = mock(LiveReadRepository.class);
  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final LiveReservationQueryService liveReservationQueryService =
      mock(LiveReservationQueryService.class);
  private final LiveCouponService liveCouponService = mock(LiveCouponService.class);
  private final LiveQueryService service = new LiveQueryServiceImpl(liveReadRepository,
      liveRepository, liveReservationQueryService, liveCouponService);

  @Test
  void 비로그인_전체_조회는_예약을_조회하지_않고_방송_중인_라이브만_시청자_수를_채운다() {
    LiveReadModel running = live(LiveStatus.RUNNING, 2410L);
    LiveReadModel paused = live(LiveStatus.PAUSED, 15L);
    LiveReadModel waiting = live(LiveStatus.CREATED, 99L);
    when(liveReadRepository.findViewerLives(List.of(), LiveCategory.FASHION, "니트", null,
        LiveSort.LATEST, 0, 12))
        .thenReturn(PageResult.of(List.of(running, paused, waiting), 0, 12, 3));
    when(liveReadRepository.countViewerLivesByStatus(LiveCategory.FASHION, "니트", null))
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
  void 목록_조회는_쿠폰_공개_상태를_쿠폰_서비스_값으로_채운다() {
    UUID unlockedCoupon = UUID.randomUUID();
    Instant unlockedAt = Instant.parse("2026-12-01T00:05:00Z");
    LiveReadModel live = live(LiveStatus.RUNNING, 3L).withEnrichment(null, List.of(),
        List.of(coupon(unlockedCoupon)), EnrichmentStatus.COMPLETED, 0);
    when(liveReadRepository.findViewerLives(List.of(), LiveCategory.FASHION, "니트", null,
        LiveSort.LATEST, 0, 12)).thenReturn(PageResult.of(List.of(live), 0, 12, 1));
    when(liveCouponService.findUnlockedAtByLive(List.of(live.liveUuid())))
        .thenReturn(Map.of(live.liveUuid(), Map.of(unlockedCoupon, unlockedAt)));

    LiveListResult result = service.search(condition(null, LiveScope.ALL, null,
        LiveSort.LATEST));

    assertThat(result.lives().content()).singleElement()
        .satisfies(summary -> assertThat(summary.live().coupons())
            .extracting(LiveReadModel.Coupon::unlocked).containsExactly(true));
  }

  @Test
  void 로그인_사용자는_예약한_라이브에_예약_여부가_표시된다() {
    LiveReadModel reserved = live(LiveStatus.CREATED, 0L);
    LiveReadModel other = live(LiveStatus.CREATED, 0L);
    when(liveReservationQueryService.findReservedLiveUuids(USER_ID))
        .thenReturn(Set.of(reserved.liveUuid()));
    when(liveReadRepository.findViewerLives(List.of(LiveStatus.CREATED, LiveStatus.READY),
        LiveCategory.FASHION, "니트", null, LiveSort.SCHEDULED, 0, 12))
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
    when(liveReadRepository.findViewerLives(any(), any(), any(), any(), any(),
        any(Integer.class), any(Integer.class))).thenReturn(PageResult.of(List.of(), 0, 12, 0));

    service.search(condition(USER_ID, LiveScope.RESERVED, null, LiveSort.LATEST));

    verify(liveReadRepository).findViewerLives(List.of(), LiveCategory.FASHION, "니트",
        reserved, LiveSort.LATEST, 0, 12);
    verify(liveReadRepository).countViewerLivesByStatus(LiveCategory.FASHION, "니트",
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
    verifyNoInteractions(liveReadRepository);
  }

  @Test
  void 상세_조회는_방송_중이면_시청자_수와_예약_여부를_채운다() {
    LiveReadModel live = live(LiveStatus.RUNNING, 1532L);
    when(liveReadRepository.findById(live.liveUuid()))
        .thenReturn(Optional.of(live));
    when(liveReservationQueryService.isReserved(live.liveUuid(), USER_ID)).thenReturn(true);

    LiveSummary result = service.getDetail(live.liveUuid(), USER_ID);

    assertThat(result.live().liveUuid()).isEqualTo(live.liveUuid());
    assertThat(result.viewerCount()).isEqualTo(1532L);
    assertThat(result.reserved()).isTrue();
  }

  @Test
  void 상세_조회는_쿠폰_공개_상태를_쿠폰_서비스_값으로_채운다() {
    UUID unlockedCoupon = UUID.randomUUID();
    UUID lockedCoupon = UUID.randomUUID();
    Instant unlockedAt = Instant.parse("2026-12-01T00:05:00Z");
    LiveReadModel live = live(LiveStatus.RUNNING, 3L).withEnrichment(null, List.of(),
        List.of(coupon(unlockedCoupon), coupon(lockedCoupon)), EnrichmentStatus.COMPLETED, 0);
    when(liveReadRepository.findById(live.liveUuid())).thenReturn(Optional.of(live));
    when(liveCouponService.findUnlockedAtByShopCoupon(live.liveUuid()))
        .thenReturn(Map.of(unlockedCoupon, unlockedAt));

    LiveSummary result = service.getDetail(live.liveUuid(), USER_ID);

    assertThat(result.live().coupons()).extracting(LiveReadModel.Coupon::unlocked)
        .containsExactly(true, false);
    assertThat(result.live().coupons()).extracting(LiveReadModel.Coupon::unlockedAt)
        .containsExactly(unlockedAt, null);
  }

  @Test
  void 상세_조회는_종료된_라이브면_시청자_수가_null이다() {
    LiveReadModel live = live(LiveStatus.TERMINATED, 1532L);
    when(liveReadRepository.findById(live.liveUuid()))
        .thenReturn(Optional.of(live));

    LiveSummary result = service.getDetail(live.liveUuid(), USER_ID);

    assertThat(result.viewerCount()).isNull();
    assertThat(result.reserved()).isFalse();
  }

  @Test
  void 상세_조회는_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveReadRepository.findById(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getDetail(liveUuid, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 상세_조회는_삭제된_라이브면_404() {
    LiveReadModel deleted = deletedLive();
    when(liveReadRepository.findById(deleted.liveUuid()))
        .thenReturn(Optional.of(deleted));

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
    verifyNoInteractions(liveReadRepository);
  }

  @Test
  void 방송_대기_중인지는_MySQL_라이브_상태가_CREATED인지로_판단한다() {
    UUID waiting = UUID.randomUUID();
    UUID running = UUID.randomUUID();
    when(liveRepository.findStatusByLiveUuid(waiting)).thenReturn(Optional.of(LiveStatus.CREATED));
    when(liveRepository.findStatusByLiveUuid(running)).thenReturn(Optional.of(LiveStatus.RUNNING));

    assertThat(service.isWaiting(waiting)).isTrue();
    assertThat(service.isWaiting(running)).isFalse();
  }

  @Test
  void 상태는_MySQL_라이브_상태로_돌려준다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findStatusByLiveUuid(liveUuid)).thenReturn(Optional.of(LiveStatus.PAUSED));

    assertThat(service.getStatus(liveUuid)).isEqualTo(LiveStatus.PAUSED);
  }

  @Test
  void 상태_조회는_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findStatusByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getStatus(liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 라이브의_쇼핑몰과_상태와_예정_시작_시각을_돌려준다() {
    UUID shopId = UUID.randomUUID();
    Live live = shopLive(shopId);
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));
    when(liveReadRepository.findById(live.getLiveUuid())).thenReturn(Optional.empty());

    ShopLiveResult result = service.getShopLive(live.getLiveUuid());

    assertThat(result.liveId()).isEqualTo(live.getLiveUuid());
    assertThat(result.shopId()).isEqualTo(shopId);
    assertThat(result.status()).isEqualTo(LiveStatus.CREATED);
    assertThat(result.scheduledStartAt()).isEqualTo(LocalDateTime.of(2099, 12, 1, 20, 0));
    assertThat(result.shopSuspended()).isFalse();
  }

  @Test
  void 읽기_모델의_쇼핑몰이_INACTIVE면_정지된_쇼핑몰로_본다() {
    Live live = shopLive(UUID.randomUUID());
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));
    when(liveReadRepository.findById(live.getLiveUuid()))
        .thenReturn(Optional.of(liveWithShop(ShopStatus.INACTIVE)));

    assertThat(service.getShopLive(live.getLiveUuid()).shopSuspended()).isTrue();
  }

  @Test
  void 읽기_모델의_쇼핑몰이_ACTIVE면_정지되지_않은_것으로_본다() {
    Live live = shopLive(UUID.randomUUID());
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));
    when(liveReadRepository.findById(live.getLiveUuid()))
        .thenReturn(Optional.of(liveWithShop(ShopStatus.ACTIVE)));

    assertThat(service.getShopLive(live.getLiveUuid()).shopSuspended()).isFalse();
  }

  @Test
  void 쇼핑몰_라이브_조회는_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getShopLive(liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 방송_대기_확인은_라이브가_없거나_삭제됐으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findStatusByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.isWaiting(liveUuid))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 수정_가능_확인은_같은_쇼핑몰의_방송_대기_라이브면_통과한다() {
    UUID shopId = UUID.randomUUID();
    Live live = waitingLive(shopId);
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    service.requireEditable(live.getLiveUuid(), shopId);
  }

  @Test
  void 수정_가능_확인은_라이브가_없으면_404() {
    UUID liveUuid = UUID.randomUUID();
    when(liveRepository.findByLiveUuid(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.requireEditable(liveUuid, UUID.randomUUID()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 수정_가능_확인은_다른_쇼핑몰의_라이브면_404() {
    Live live = waitingLive(UUID.randomUUID());
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.requireEditable(live.getLiveUuid(), UUID.randomUUID()))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
  }

  @Test
  void 수정_가능_확인은_방송_대기_중이_아니면_409() {
    UUID shopId = UUID.randomUUID();
    Live live = waitingLive(shopId);
    live.start(LocalDateTime.of(2026, 12, 2, 10, 0));
    when(liveRepository.findByLiveUuid(live.getLiveUuid())).thenReturn(Optional.of(live));

    assertThatThrownBy(() -> service.requireEditable(live.getLiveUuid(), shopId))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
  }

  @Test
  void 같은_목록_조회는_공개_데이터를_캐시에서_읽고_예약_여부는_사용자마다_따로_채운다() {
    LiveReadModel live = live(LiveStatus.CREATED, 0L);
    UUID otherUser = UUID.randomUUID();
    when(liveReservationQueryService.findReservedLiveUuids(USER_ID))
        .thenReturn(Set.of(live.liveUuid()));
    when(liveReservationQueryService.findReservedLiveUuids(otherUser)).thenReturn(Set.of());
    when(liveReadRepository.findViewerLives(List.of(), LiveCategory.FASHION, "니트", null,
        LiveSort.LATEST, 0, 12)).thenReturn(PageResult.of(List.of(live), 0, 12, 1));

    LiveListResult first = service.search(condition(USER_ID, LiveScope.ALL, null,
        LiveSort.LATEST));
    LiveListResult second = service.search(condition(otherUser, LiveScope.ALL, null,
        LiveSort.LATEST));

    assertThat(first.lives().content()).extracting(LiveSummary::reserved).containsExactly(true);
    assertThat(second.lives().content()).extracting(LiveSummary::reserved).containsExactly(false);
    verify(liveReadRepository, times(1)).findViewerLives(List.of(), LiveCategory.FASHION,
        "니트", null, LiveSort.LATEST, 0, 12);
  }

  @Test
  void 캐시_스위치를_끄면_같은_목록_조회도_매번_DB를_조회한다() {
    LiveQueryServiceImpl uncached = new LiveQueryServiceImpl(liveReadRepository, liveRepository,
        liveReservationQueryService, liveCouponService);
    ReflectionTestUtils.setField(uncached, "cacheEnabled", false);
    when(liveReadRepository.findViewerLives(List.of(), LiveCategory.FASHION, "니트", null,
        LiveSort.LATEST, 0, 12)).thenReturn(PageResult.of(List.of(), 0, 12, 0));

    uncached.search(condition(null, LiveScope.ALL, null, LiveSort.LATEST));
    uncached.search(condition(null, LiveScope.ALL, null, LiveSort.LATEST));

    verify(liveReadRepository, times(2)).findViewerLives(List.of(), LiveCategory.FASHION, "니트",
        null, LiveSort.LATEST, 0, 12);
  }

  @Test
  void 예약_범위_조회는_사용자별_결과이므로_캐시하지_않는다() {
    Set<UUID> reserved = Set.of(UUID.randomUUID());
    when(liveReservationQueryService.findReservedLiveUuids(USER_ID)).thenReturn(reserved);
    when(liveReadRepository.findViewerLives(any(), any(), any(), any(), any(),
        any(Integer.class), any(Integer.class))).thenReturn(PageResult.of(List.of(), 0, 12, 0));

    service.search(condition(USER_ID, LiveScope.RESERVED, null, LiveSort.LATEST));
    service.search(condition(USER_ID, LiveScope.RESERVED, null, LiveSort.LATEST));

    verify(liveReadRepository, times(2)).findViewerLives(List.of(), LiveCategory.FASHION,
        "니트", reserved, LiveSort.LATEST, 0, 12);
  }

  @Test
  void 같은_상세_조회는_읽기_모델을_캐시에서_읽고_예약_여부는_사용자마다_따로_채운다() {
    LiveReadModel live = live(LiveStatus.RUNNING, 7L);
    UUID otherUser = UUID.randomUUID();
    when(liveReadRepository.findById(live.liveUuid())).thenReturn(Optional.of(live));
    when(liveReservationQueryService.isReserved(live.liveUuid(), USER_ID)).thenReturn(true);
    when(liveReservationQueryService.isReserved(live.liveUuid(), otherUser)).thenReturn(false);

    LiveSummary first = service.getDetail(live.liveUuid(), USER_ID);
    LiveSummary second = service.getDetail(live.liveUuid(), otherUser);

    assertThat(first.reserved()).isTrue();
    assertThat(second.reserved()).isFalse();
    verify(liveReadRepository, times(1)).findById(live.liveUuid());
  }

  @Test
  void 캐시에_있는_상세라도_없는_라이브_요청은_404이고_다시_조회한다() {
    UUID liveUuid = UUID.randomUUID();
    when(liveReadRepository.findById(liveUuid)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.getDetail(liveUuid, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    assertThatThrownBy(() -> service.getDetail(liveUuid, USER_ID))
        .isInstanceOf(BusinessException.class)
        .extracting("errorCode").isEqualTo(LiveErrorCode.LIVE_NOT_FOUND);
    verify(liveReadRepository, times(2)).findById(liveUuid);
  }

  private Live waitingLive(UUID shopId) {
    return Live.create(shopId, USER_ID, LiveCategory.FASHION, 1L, "겨울 니트", null,
        LocalDateTime.of(2026, 12, 2, 10, 0), LocalDateTime.of(2026, 12, 2, 11, 0),
        LocalDateTime.of(2026, 12, 1, 9, 0));
  }

  private Live shopLive(UUID shopId) {
    LocalDateTime start = LocalDateTime.of(2099, 12, 1, 20, 0);
    return Live.create(shopId, USER_ID, LiveCategory.FASHION, 1L, "겨울 니트", null, start,
        start.plusHours(1), LocalDateTime.of(2099, 12, 1, 9, 0));
  }

  private LiveReadModel liveWithShop(ShopStatus shopStatus) {
    Instant now = Instant.parse("2026-12-01T11:00:00Z");
    return new LiveReadModel(UUID.randomUUID(), LiveStatus.CREATED, null, null, "겨울 니트", null,
        null, LiveCategory.FASHION, List.of(), now, now.plusSeconds(3600), now.plusSeconds(600),
        null, null, null, new Shop(UUID.randomUUID(), "니트샵", null, shopStatus), List.of(),
        List.of(), List.of(), false, true, null, null, null, null, null, 0L, 0L, false, 0L, null,
        now, now);
  }

  private LiveSearchCondition condition(UUID userId, LiveScope scope, LiveStatusFilter status,
      LiveSort sort) {
    return new LiveSearchCondition(userId, scope, status, LiveCategory.FASHION, "니트", sort, 0,
        12);
  }

  private LiveReadModel.Coupon coupon(UUID couponUuid) {
    return new LiveReadModel.Coupon(couponUuid, "라이브 쿠폰", DiscountType.AMOUNT, 1000L, null,
        0L, null, 1, false, null);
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

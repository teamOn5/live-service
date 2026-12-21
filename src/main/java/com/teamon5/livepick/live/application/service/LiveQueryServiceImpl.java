package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.domain.enums.LiveCategory;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import com.teamon5.livepick.live.domain.enums.ShopStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.livecoupon.application.service.LiveCouponService;
import com.teamon5.livepick.live.infrastructure.cache.ShortLivedCache;
import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveQueryServiceImpl implements LiveQueryService {

  // 공개 데이터(목록 페이지, 상세 읽기 모델)만 짧게 캐시한다. 예약 여부는 사용자마다 달라서 캐시하지 않는다.
  private static final Duration PUBLIC_CACHE_TTL = Duration.ofSeconds(2);
  private static final int LIST_CACHE_MAX_ENTRIES = 1_000;
  private static final int DETAIL_CACHE_MAX_ENTRIES = 10_000;

  private final LiveReadRepository liveReadRepository;
  private final LiveRepository liveRepository;
  private final LiveReservationQueryService liveReservationQueryService;
  private final LiveCouponService liveCouponService;
  private final ShortLivedCache<ListCacheKey, PublicListPage> listCache =
      new ShortLivedCache<>(PUBLIC_CACHE_TTL, LIST_CACHE_MAX_ENTRIES);
  private final ShortLivedCache<UUID, LiveReadModel> detailCache =
      new ShortLivedCache<>(PUBLIC_CACHE_TTL, DETAIL_CACHE_MAX_ENTRIES);

  // 부하 테스트에서 같은 이미지로 캐시 on/off를 비교하려고 둔 스위치다.
  @Value("${live.query-cache.enabled:true}")
  private boolean cacheEnabled = true;

  @Override
  public LiveListResult search(LiveSearchCondition condition) {
    validateSort(condition.sort(), condition.status());
    Set<UUID> reservedLiveUuids = findReservedLiveUuids(condition);
    if (condition.scope() == LiveScope.RESERVED) {
      return toResult(loadListPage(condition, reservedLiveUuids), reservedLiveUuids);
    }
    PublicListPage page = cacheEnabled
        ? listCache.get(ListCacheKey.from(condition), key -> loadListPage(condition, null))
        : loadListPage(condition, null);
    return toResult(page, reservedLiveUuids);
  }

  private PublicListPage loadListPage(LiveSearchCondition condition, Set<UUID> scopeFilter) {
    PageResult<LiveReadModel> lives = withCouponUnlocks(findLives(condition, scopeFilter));
    Map<LiveStatus, Long> statusCounts = liveReadRepository.countViewerLivesByStatus(
        condition.category(), condition.keyword(), scopeFilter);
    return new PublicListPage(lives, statusCounts);
  }

  private LiveListResult toResult(PublicListPage page, Set<UUID> reservedLiveUuids) {
    return new LiveListResult(page.lives().map(live -> toSummary(live, reservedLiveUuids)),
        page.statusCounts());
  }

  // 목록 한 페이지의 쿠폰 공개 상태를 한 번의 조회로 채운다. 라이브마다 따로 조회하지 않는다.
  private PageResult<LiveReadModel> withCouponUnlocks(PageResult<LiveReadModel> lives) {
    List<UUID> liveUuids = lives.content().stream()
        .map(LiveReadModel::liveUuid)
        .toList();
    Map<UUID, Map<UUID, Instant>> unlockedByLive =
        liveCouponService.findUnlockedAtByLive(liveUuids);
    return lives.map(live -> live.withCouponUnlocks(
        unlockedByLive.getOrDefault(live.liveUuid(), Map.of())));
  }

  @Override
  public LiveSummary getDetail(UUID liveUuid, UUID userId) {
    requireLogin(userId);
    LiveReadModel live = findLive(liveUuid);
    boolean reserved = liveReservationQueryService.isReserved(liveUuid, userId);
    return new LiveSummary(live, viewerCount(live), reserved);
  }

  @Override
  public boolean isWaiting(UUID liveUuid) {
    return findStatus(liveUuid).isWaiting();
  }

  @Override
  public List<UUID> findCreatedLiveUuidsScheduledBefore(LocalDateTime at) {
    return liveRepository.findCreatedLiveUuidsScheduledBefore(at);
  }

  @Override
  public LiveStatus getStatus(UUID liveUuid) {
    return findStatus(liveUuid);
  }

  @Override
  public boolean isChatEnabled(UUID liveUuid) {
    return liveRepository.findByLiveUuid(liveUuid)
        .map(Live::isChatEnabled)
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
  }

  @Override
  public ShopLiveResult getShopLive(UUID liveUuid) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    return ShopLiveResult.of(live, isShopSuspended(liveUuid));
  }

  // 쇼핑몰 정지는 shop-service 이벤트로 읽기 모델에 반영된다. 아직 읽기 모델이 없으면 정지로 보지 않는다.
  private boolean isShopSuspended(UUID liveUuid) {
    return liveReadRepository.findById(liveUuid)
        .map(LiveReadModel::shop)
        .map(shop -> shop.status() == ShopStatus.INACTIVE)
        .orElse(false);
  }

  private LiveStatus findStatus(UUID liveUuid) {
    return liveRepository.findStatusByLiveUuid(liveUuid)
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
  }

  // 다른 쇼핑몰의 라이브는 존재 여부를 드러내지 않도록 없는 라이브와 같은 404로 응답한다.
  @Override
  public void requireEditable(UUID liveUuid, UUID shopId) {
    Live live = liveRepository.findByLiveUuid(liveUuid)
        .filter(found -> found.getShopId().equals(shopId))
        .orElseThrow(() -> new BusinessException(LiveErrorCode.LIVE_NOT_FOUND));
    requireCreated(live);
  }

  private void requireCreated(Live live) {
    if (!live.getStatus().isWaiting()) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
  }

  private void requireLogin(UUID userId) {
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
  }

  // 삭제 여부는 캐시한 값에서도 매번 확인한다. 없는 라이브는 캐시하지 않는다.
  private LiveReadModel findLive(UUID liveUuid) {
    LiveReadModel live = cacheEnabled
        ? detailCache.get(liveUuid, this::loadDetail)
        : loadDetail(liveUuid);
    if (live == null || live.deleted()) {
      throw new BusinessException(LiveErrorCode.LIVE_NOT_FOUND);
    }
    return live;
  }

  private LiveReadModel loadDetail(UUID liveUuid) {
    return liveReadRepository.findById(liveUuid)
        .map(live -> live.withCouponUnlocks(
            liveCouponService.findUnlockedAtByShopCoupon(liveUuid)))
        .orElse(null);
  }

  private void validateSort(LiveSort sort, LiveStatusFilter status) {
    if (sort == LiveSort.SCHEDULED && status != LiveStatusFilter.WAITING) {
      throw new BusinessException(LiveErrorCode.SCHEDULED_SORT_REQUIRES_WAITING);
    }
  }

  private Set<UUID> findReservedLiveUuids(LiveSearchCondition condition) {
    if (condition.userId() == null) {
      if (condition.scope() == LiveScope.RESERVED) {
        throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
      }
      return Set.of();
    }
    return liveReservationQueryService.findReservedLiveUuids(condition.userId());
  }

  private PageResult<LiveReadModel> findLives(LiveSearchCondition condition,
      Set<UUID> scopeFilter) {
    List<LiveStatus> statuses =
        condition.status() == null ? List.of() : condition.status().statuses();
    return liveReadRepository.findViewerLives(statuses, condition.category(),
        condition.keyword(), scopeFilter, condition.sort(), condition.page(), condition.size());
  }

  private LiveSummary toSummary(LiveReadModel live, Set<UUID> reservedLiveUuids) {
    return new LiveSummary(live, viewerCount(live), reservedLiveUuids.contains(live.liveUuid()));
  }

  private Long viewerCount(LiveReadModel live) {
    return live.onAir() ? live.viewerCount() : null;
  }

  private record PublicListPage(PageResult<LiveReadModel> lives,
      Map<LiveStatus, Long> statusCounts) {}

  private record ListCacheKey(LiveStatusFilter status, LiveCategory category, String keyword,
      LiveSort sort, int page, int size) {

    static ListCacheKey from(LiveSearchCondition condition) {
      return new ListCacheKey(condition.status(), condition.category(), condition.keyword(),
          condition.sort(), condition.page(), condition.size());
    }
  }
}

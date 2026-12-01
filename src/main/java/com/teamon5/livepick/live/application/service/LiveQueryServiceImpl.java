package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.page.PageResult;
import com.teamon5.livepick.live.application.dto.LiveListResult;
import com.teamon5.livepick.live.application.dto.LiveSearchCondition;
import com.teamon5.livepick.live.application.dto.LiveSummary;
import com.teamon5.livepick.live.domain.enums.LiveScope;
import com.teamon5.livepick.live.domain.enums.LiveSort;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.enums.LiveStatusFilter;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.LiveReadModel;
import com.teamon5.livepick.live.infrastructure.mongodb.repository.LiveReadQueryRepository;
import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveQueryServiceImpl implements LiveQueryService {

  private static final Set<LiveStatus> ON_AIR = Set.of(LiveStatus.RUNNING, LiveStatus.PAUSED);

  private final LiveReadQueryRepository liveReadQueryRepository;
  private final LiveReservationQueryService liveReservationQueryService;

  @Override
  public LiveListResult search(LiveSearchCondition condition) {
    validateSort(condition.sort(), condition.status());
    Set<UUID> reservedLiveUuids = findReservedLiveUuids(condition);
    Set<UUID> scopeFilter =
        condition.scope() == LiveScope.RESERVED ? reservedLiveUuids : null;
    PageResult<LiveReadModel> lives = findLives(condition, scopeFilter);
    Map<LiveStatus, Long> statusCounts = liveReadQueryRepository.countViewerLivesByStatus(
        condition.category(), condition.keyword(), scopeFilter);
    return new LiveListResult(lives.map(live -> toSummary(live, reservedLiveUuids)),
        statusCounts);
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
    return liveReadQueryRepository.findViewerLives(statuses, condition.category(),
        condition.keyword(), scopeFilter, condition.sort(), condition.page(), condition.size());
  }

  private LiveSummary toSummary(LiveReadModel live, Set<UUID> reservedLiveUuids) {
    Long viewerCount = ON_AIR.contains(live.status()) ? live.viewerCount() : null;
    return new LiveSummary(live, viewerCount, reservedLiveUuids.contains(live.liveUuid()));
  }
}

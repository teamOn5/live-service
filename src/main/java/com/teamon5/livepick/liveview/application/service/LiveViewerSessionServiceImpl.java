package com.teamon5.livepick.liveview.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.event.live.LiveEnteredEvent;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveview.application.client.LiveViewerEventPublisher;
import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveViewerSessionServiceImpl implements LiveViewerSessionService {

  private static final Set<LiveStatus> VIEWABLE_STATUSES =
      EnumSet.of(LiveStatus.RUNNING, LiveStatus.PAUSED);

  private final LiveQueryService liveQueryService;
  private final ViewerSessionRepository viewerSessionRepository;
  private final LiveViewerEventPublisher liveViewerEventPublisher;

  // 입장할 때마다 누적 입장자에 더하고 입장 이벤트를 발행한다. 재입장도 기록을 남긴다.
  @Override
  public ViewerEnterResult enter(UUID liveUuid, UUID userId, String deviceId) {
    requireLogin(userId);
    requireViewable(liveUuid);
    UUID sessionId = viewerSessionRepository.registerOrGet(liveUuid, deviceId, UUID.randomUUID());
    viewerSessionRepository.addVisitor(liveUuid, userId);
    liveViewerEventPublisher.publishEntered(
        new LiveEnteredEvent(liveUuid, sessionId, userId, deviceId));
    return new ViewerEnterResult(sessionId, viewerSessionRepository.countViewers(liveUuid));
  }

  private void requireLogin(UUID userId) {
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
  }

  private void requireViewable(UUID liveUuid) {
    if (!VIEWABLE_STATUSES.contains(liveQueryService.getStatus(liveUuid))) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
  }
}

package com.teamon5.livepick.liveview.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import com.teamon5.livepick.liveview.domain.enums.LiveLeftReason;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.model.StaleViewer;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import com.teamon5.livepick.liveview.domain.repository.ViewerSessionRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveViewerSessionServiceImpl implements LiveViewerSessionService {

  private static final Set<LiveStatus> VIEWABLE_STATUSES =
      EnumSet.of(LiveStatus.RUNNING, LiveStatus.PAUSED);
  private static final long HEARTBEAT_TIMEOUT_MILLIS = 60_000;

  private final LiveQueryService liveQueryService;
  private final ViewerSessionRepository viewerSessionRepository;
  private final LiveViewerOutboxRepository liveViewerOutboxRepository;

  // 같은 기기가 다른 라이브에 들어오면 이전 라이브에서 먼저 퇴장시킨다.
  // 입장할 때마다 Outbox를 PENDING으로 먼저 남기고, Redis 입장이 끝나면 READY로 바꾼다.
  @Override
  public ViewerEnterResult enter(UUID liveUuid, UUID userId, String deviceId) {
    requireLogin(userId);
    requireViewable(liveUuid);
    Optional<UUID> previousLiveUuid =
        viewerSessionRepository.switchCurrentLive(userId, deviceId, liveUuid);
    if (previousLiveUuid.isPresent() && !previousLiveUuid.get().equals(liveUuid)) {
      leaveViewer(previousLiveUuid.get(), userId, deviceId, LiveLeftReason.SWITCHED_LIVE,
          Instant.now());
    }
    LiveViewerOutbox outbox = liveViewerOutboxRepository.save(
        LiveViewerOutbox.pending(liveUuid, userId, deviceId, Instant.now()));
    UUID sessionId =
        viewerSessionRepository.registerOrGet(liveUuid, userId, deviceId, UUID.randomUUID());
    viewerSessionRepository.addVisitor(liveUuid, userId);
    outbox.markReady(sessionId);
    liveViewerOutboxRepository.save(outbox);
    return new ViewerEnterResult(sessionId, viewerSessionRepository.countViewers(liveUuid));
  }

  // 세션이 없으면(이미 자동 퇴장됐거나 입장한 적이 없으면) 409로 응답해 재입장을 유도한다.
  @Override
  public long heartbeat(UUID liveUuid, UUID userId, String deviceId) {
    requireLogin(userId);
    requireViewable(liveUuid);
    if (!viewerSessionRepository.refreshHeartbeat(liveUuid, userId, deviceId,
        System.currentTimeMillis())) {
      throw new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION);
    }
    return viewerSessionRepository.countViewers(liveUuid);
  }

  // 대상이 없어도 성공으로 본다. 실제로 지운 경우에만 퇴장 이벤트를 발행 대상으로 남긴다.
  @Override
  public void leave(UUID liveUuid, UUID userId, String deviceId) {
    requireLogin(userId);
    leaveViewer(liveUuid, userId, deviceId, LiveLeftReason.USER_EXIT, Instant.now());
  }

  // 방송 상태와 무관하게 값을 돌려준다. 종료된 방송도 마지막 수치를 보여주기 위해서다.
  @Override
  public List<UUID> findActiveLiveUuids() {
    return viewerSessionRepository.findActiveLiveUuids();
  }

  @Override
  public ViewerCountResult countViewers(UUID liveUuid) {
    return new ViewerCountResult(viewerSessionRepository.countViewers(liveUuid),
        viewerSessionRepository.countVisitors(liveUuid));
  }

  // 하트비트가 끊긴 시청자를 찾아 자동 퇴장시킨다. 이벤트 시각은 마지막 하트비트 시각이다.
  @Override
  public void expireStaleViewers(long nowMillis) {
    long cutoffMillis = nowMillis - HEARTBEAT_TIMEOUT_MILLIS;
    for (UUID liveUuid : viewerSessionRepository.findActiveLiveUuids()) {
      for (StaleViewer stale : viewerSessionRepository.findStaleViewers(liveUuid, cutoffMillis)) {
        expireViewer(liveUuid, stale, cutoffMillis);
      }
      viewerSessionRepository.deactivateIfEmpty(liveUuid);
    }
  }

  private void expireViewer(UUID liveUuid, StaleViewer stale, long cutoffMillis) {
    LiveViewerOutbox outbox = liveViewerOutboxRepository.save(LiveViewerOutbox.pendingLeft(
        liveUuid, stale.userId(), stale.deviceId(), LiveLeftReason.HEARTBEAT_TIMEOUT,
        Instant.ofEpochMilli(stale.lastHeartbeatMillis())));
    finishLeave(outbox, viewerSessionRepository.removeIfStale(liveUuid, stale.userId(),
        stale.deviceId(), cutoffMillis));
  }

  private void leaveViewer(UUID liveUuid, UUID userId, String deviceId, String reason,
      Instant now) {
    LiveViewerOutbox outbox = liveViewerOutboxRepository.save(
        LiveViewerOutbox.pendingLeft(liveUuid, userId, deviceId, reason, now));
    finishLeave(outbox, viewerSessionRepository.removeViewer(liveUuid, userId, deviceId));
  }

  private void finishLeave(LiveViewerOutbox outbox, Optional<UUID> removedSessionId) {
    if (removedSessionId.isPresent()) {
      outbox.markReady(removedSessionId.get());
    } else {
      outbox.markSkipped();
    }
    liveViewerOutboxRepository.save(outbox);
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

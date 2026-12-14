package com.teamon5.livepick.live.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveExpirationServiceImpl implements LiveExpirationService {

  private static final List<LiveStatus> ON_AIR_STATUSES =
      List.of(LiveStatus.RUNNING, LiveStatus.PAUSED);
  private static final List<LiveStatus> WAITING_STATUSES =
      List.of(LiveStatus.CREATED, LiveStatus.READY);

  private final LiveRepository liveRepository;
  private final LiveCommandService liveCommandService;

  // 방송마다 따로 처리한다. 다른 요청이 먼저 상태를 바꾼 방송은 상태 전이 충돌이 나므로 건너뛰고 다음 방송을 계속 처리한다.
  @Override
  public void expireLives(LocalDateTime now) {
    for (UUID liveUuid : liveRepository.findLiveUuidsInStatusesScheduledEndBefore(
        ON_AIR_STATUSES, now)) {
      runSkippingConflict(() -> liveCommandService.endByScheduledTime(liveUuid));
    }
    LocalDateTime startDeadline = now.minusMinutes(Live.AUTO_CANCEL_MINUTES);
    for (UUID liveUuid : liveRepository.findLiveUuidsInStatusesScheduledStartBefore(
        WAITING_STATUSES, startDeadline)) {
      runSkippingConflict(() -> liveCommandService.cancelNotStarted(liveUuid));
    }
  }

  private static void runSkippingConflict(Runnable transition) {
    try {
      transition.run();
    } catch (BusinessException e) {
      // 상태 전이 충돌은 다른 요청이 이미 처리했다는 뜻이므로 무시한다.
    }
  }
}

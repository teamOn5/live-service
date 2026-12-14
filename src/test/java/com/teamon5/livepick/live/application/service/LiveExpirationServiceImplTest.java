package com.teamon5.livepick.live.application.service;

import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.live.domain.exception.LiveErrorCode;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class LiveExpirationServiceImplTest {

  private static final LocalDateTime NOW = LocalDateTime.of(2099, 12, 1, 22, 0);

  private final LiveRepository liveRepository = mock(LiveRepository.class);
  private final LiveCommandService liveCommandService = mock(LiveCommandService.class);
  private final LiveExpirationService service =
      new LiveExpirationServiceImpl(liveRepository, liveCommandService);

  @Test
  void 예정_종료가_지난_방송은_종료하고_시작_허용_시간이_지난_대기_방송은_취소한다() {
    UUID runningLive = UUID.randomUUID();
    UUID waitingLive = UUID.randomUUID();
    when(liveRepository.findLiveUuidsInStatusesScheduledEndBefore(anyCollection(), eq(NOW)))
        .thenReturn(List.of(runningLive));
    when(liveRepository.findLiveUuidsInStatusesScheduledStartBefore(anyCollection(),
        eq(NOW.minusMinutes(Live.AUTO_CANCEL_MINUTES)))).thenReturn(List.of(waitingLive));

    service.expireLives(NOW);

    InOrder order = inOrder(liveCommandService);
    order.verify(liveCommandService).endByScheduledTime(runningLive);
    order.verify(liveCommandService).cancelNotStarted(waitingLive);
  }

  @Test
  void 상태_전이가_충돌한_방송은_건너뛰고_다음_방송을_계속_처리한다() {
    UUID conflicted = UUID.randomUUID();
    UUID next = UUID.randomUUID();
    when(liveRepository.findLiveUuidsInStatusesScheduledEndBefore(anyCollection(), eq(NOW)))
        .thenReturn(List.of(conflicted, next));
    doThrow(new BusinessException(LiveErrorCode.INVALID_LIVE_STATUS_TRANSITION))
        .when(liveCommandService).endByScheduledTime(conflicted);

    service.expireLives(NOW);

    verify(liveCommandService).endByScheduledTime(next);
  }
}

package com.teamon5.livepick.liveview.infrastructure.scheduler;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import org.junit.jupiter.api.Test;

class LiveViewerStaleSchedulerTest {

  private final LiveViewerSessionService liveViewerSessionService =
      mock(LiveViewerSessionService.class);
  private final LiveViewerStaleScheduler scheduler =
      new LiveViewerStaleScheduler(liveViewerSessionService);

  @Test
  void 주기적으로_자동_퇴장_정리를_호출한다() {
    scheduler.expireStaleViewers();

    verify(liveViewerSessionService).expireStaleViewers(anyLong());
  }
}

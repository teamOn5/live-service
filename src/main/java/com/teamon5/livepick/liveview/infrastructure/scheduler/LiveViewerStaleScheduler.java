package com.teamon5.livepick.liveview.infrastructure.scheduler;

import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveViewerStaleScheduler {

  private final LiveViewerSessionService liveViewerSessionService;

  @Scheduled(fixedDelay = 10_000)
  public void expireStaleViewers() {
    liveViewerSessionService.expireStaleViewers(System.currentTimeMillis());
  }
}

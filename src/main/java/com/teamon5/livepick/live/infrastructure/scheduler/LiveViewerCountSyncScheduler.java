package com.teamon5.livepick.live.infrastructure.scheduler;

import com.teamon5.livepick.live.application.service.LiveViewerCountSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveViewerCountSyncScheduler {

  private final LiveViewerCountSyncService liveViewerCountSyncService;

  @Scheduled(fixedDelayString = "${live.viewer-count.sync-interval-ms:60000}")
  public void syncReadModel() {
    liveViewerCountSyncService.syncReadModel();
  }

  @Scheduled(fixedDelayString = "${live.viewer-count.broadcast-interval-ms:1000}")
  public void broadcast() {
    liveViewerCountSyncService.broadcast();
  }
}

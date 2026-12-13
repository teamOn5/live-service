package com.teamon5.livepick.live.infrastructure.scheduler;

import com.teamon5.livepick.live.application.service.LiveReadEnrichmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveReadEnrichmentScheduler {

  private static final int BATCH_SIZE = 50;

  private final LiveReadEnrichmentService liveReadEnrichmentService;

  @Scheduled(fixedDelayString = "${live.read.enrichment.retry-delay:30000}")
  public void retryPending() {
    liveReadEnrichmentService.retryPending(BATCH_SIZE);
  }
}

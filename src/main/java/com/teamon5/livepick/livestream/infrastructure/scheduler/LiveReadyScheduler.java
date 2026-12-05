package com.teamon5.livepick.livestream.infrastructure.scheduler;

import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveReadyScheduler {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveStreamService liveStreamService;

  @Scheduled(fixedDelayString = "${livestream.ready.check-interval:60000}",
      initialDelayString = "${livestream.ready.check-interval:60000}")
  public void markReadyLives() {
    liveStreamService.markReadyLives(LocalDateTime.now(LIVE_ZONE));
  }
}

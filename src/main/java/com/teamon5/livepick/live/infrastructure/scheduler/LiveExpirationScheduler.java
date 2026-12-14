package com.teamon5.livepick.live.infrastructure.scheduler;

import com.teamon5.livepick.live.application.service.LiveExpirationService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveExpirationScheduler {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveExpirationService liveExpirationService;

  @Scheduled(fixedDelayString = "${live.expiration.check-interval:60000}",
      initialDelayString = "${live.expiration.check-interval:60000}")
  public void expireLives() {
    liveExpirationService.expireLives(LocalDateTime.now(LIVE_ZONE));
  }
}

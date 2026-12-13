package com.teamon5.livepick.livestream.infrastructure.scheduler;

import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 녹화 변환 워커는 같은 이미지로 뜨므로 이 스케줄러를 끈다. 준비됨 전환은 API 서버에서만 돈다.
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "livestream.ready.enabled", matchIfMissing = true)
public class LiveReadyScheduler {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveStreamService liveStreamService;

  @Scheduled(fixedDelayString = "${livestream.ready.check-interval:60000}",
      initialDelayString = "${livestream.ready.check-interval:60000}")
  public void markReadyLives() {
    liveStreamService.markReadyLives(LocalDateTime.now(LIVE_ZONE));
  }
}

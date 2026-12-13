package com.teamon5.livepick.live.application.service;

import com.teamon5.livepick.live.domain.repository.LiveReadRepository;
import com.teamon5.livepick.liveview.application.service.LiveViewerSessionService;
import com.teamon5.livepick.livestream.application.client.LiveRealtimePublisher;
import com.teamon5.livepick.livestream.application.dto.LiveViewerCountBroadcast;
import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveViewerCountSyncServiceImpl implements LiveViewerCountSyncService {

  private static final String VIEWER_COUNT_TYPE = "VIEWER_COUNT";

  private final LiveViewerSessionService liveViewerSessionService;
  private final LiveReadRepository liveReadRepository;
  private final LiveRealtimePublisher liveRealtimePublisher;

  // 직전 주기에 접속자가 있던 라이브다. 접속자가 모두 나간 라이브는 이번 주기에 0으로 한 번 반영하기 위해 기억한다.
  private final Set<UUID> previouslyActiveLives = ConcurrentHashMap.newKeySet();

  @Override
  public void sync() {
    Set<UUID> activeLives = Set.copyOf(liveViewerSessionService.findActiveLiveUuids());
    for (UUID liveUuid : activeLives) {
      apply(liveUuid, liveViewerSessionService.countViewers(liveUuid).viewerCount());
    }
    for (UUID liveUuid : previouslyActiveLives) {
      if (!activeLives.contains(liveUuid)) {
        apply(liveUuid, 0L);
      }
    }
    previouslyActiveLives.clear();
    previouslyActiveLives.addAll(activeLives);
  }

  private void apply(UUID liveUuid, long viewerCount) {
    liveReadRepository.findById(liveUuid)
        .filter(live -> live.viewerCount() != viewerCount)
        .ifPresent(live -> liveReadRepository.save(live.withViewerCount(viewerCount)));
    LiveViewerCountBroadcast payload = new LiveViewerCountBroadcast(viewerCount);
    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, VIEWER_COUNT_TYPE,
        payload);
    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.SELLER, VIEWER_COUNT_TYPE,
        payload);
  }
}

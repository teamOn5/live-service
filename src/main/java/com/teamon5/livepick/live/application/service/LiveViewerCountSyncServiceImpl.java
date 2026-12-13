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

  // 각 작업이 직전 실행 때 접속자가 있던 라이브다. 접속자가 모두 나간 라이브에 0을 한 번 반영하거나 보내기 위해 기억한다.
  private final Set<UUID> activeAtLastSync = ConcurrentHashMap.newKeySet();
  private final Set<UUID> activeAtLastBroadcast = ConcurrentHashMap.newKeySet();

  @Override
  public void syncReadModel() {
    Set<UUID> activeLives = activeLives();
    for (UUID liveUuid : activeLives) {
      saveIfChanged(liveUuid, viewerCount(liveUuid));
    }
    for (UUID liveUuid : activeAtLastSync) {
      if (!activeLives.contains(liveUuid)) {
        saveIfChanged(liveUuid, 0L);
      }
    }
    activeAtLastSync.clear();
    activeAtLastSync.addAll(activeLives);
  }

  @Override
  public void broadcast() {
    Set<UUID> activeLives = activeLives();
    for (UUID liveUuid : activeLives) {
      publish(liveUuid, viewerCount(liveUuid));
    }
    for (UUID liveUuid : activeAtLastBroadcast) {
      if (!activeLives.contains(liveUuid)) {
        publish(liveUuid, 0L);
      }
    }
    activeAtLastBroadcast.clear();
    activeAtLastBroadcast.addAll(activeLives);
  }

  private Set<UUID> activeLives() {
    return Set.copyOf(liveViewerSessionService.findActiveLiveUuids());
  }

  private long viewerCount(UUID liveUuid) {
    return liveViewerSessionService.countViewers(liveUuid).viewerCount();
  }

  private void saveIfChanged(UUID liveUuid, long viewerCount) {
    liveReadRepository.findById(liveUuid)
        .filter(live -> live.viewerCount() != viewerCount)
        .ifPresent(live -> liveReadRepository.save(live.withViewerCount(viewerCount)));
  }

  private void publish(UUID liveUuid, long viewerCount) {
    LiveViewerCountBroadcast payload = new LiveViewerCountBroadcast(viewerCount);
    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.VIEWERS, VIEWER_COUNT_TYPE,
        payload);
    liveRealtimePublisher.publish(liveUuid, LiveRealtimeAudience.SELLER, VIEWER_COUNT_TYPE,
        payload);
  }
}

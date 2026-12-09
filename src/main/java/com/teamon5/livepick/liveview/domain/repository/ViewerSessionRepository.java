package com.teamon5.livepick.liveview.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ViewerSessionRepository {

  // 같은 회원·기기의 세션이 이미 있으면 새 세션을 만들지 않고 기존 세션을 돌려준다.
  UUID registerOrGet(UUID liveUuid, UUID userId, String deviceId, UUID sessionId);

  // 세션이 남아 있을 때만 하트비트 시각을 갱신한다. 이미 지워졌으면 false.
  boolean refreshHeartbeat(UUID liveUuid, UUID userId, String deviceId, long nowMillis);

  // 시청자를 지우고 지운 세션 ID를 돌려준다. 이미 없었으면 빈 값이다.
  Optional<UUID> removeViewer(UUID liveUuid, UUID userId, String deviceId);

  // 하트비트 시각이 cutoffMillis 이하인 시청자를 지우고 세션도 지운다.
  void removeStaleViewers(UUID liveUuid, long cutoffMillis);

  List<UUID> findActiveLiveUuids();

  void addVisitor(UUID liveUuid, UUID userId);

  long countViewers(UUID liveUuid);

  long countVisitors(UUID liveUuid);
}

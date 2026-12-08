package com.teamon5.livepick.liveview.domain.repository;

import java.util.UUID;

public interface ViewerSessionRepository {

  // 같은 기기의 세션이 이미 있으면 새 세션을 만들지 않고 기존 세션 ID를 돌려준다.
  UUID registerOrGet(UUID liveUuid, String deviceId, UUID sessionId);

  void addVisitor(UUID liveUuid, UUID userId);

  long countViewers(UUID liveUuid);

  long countVisitors(UUID liveUuid);
}

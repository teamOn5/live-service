package com.teamon5.livepick.liveview.application.service;

import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;
import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import java.util.List;
import java.util.UUID;

public interface LiveViewerSessionService {

  ViewerEnterResult enter(UUID liveUuid, UUID userId, String deviceId);

  long heartbeat(UUID liveUuid, UUID userId, String deviceId);

  void leave(UUID liveUuid, UUID userId, String deviceId);

  ViewerCountResult countViewers(UUID liveUuid);

  List<UUID> findActiveLiveUuids();

  void expireStaleViewers(long nowMillis);
}

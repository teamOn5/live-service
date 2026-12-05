package com.teamon5.livepick.livestream.domain.repository;

import java.util.UUID;

public interface IngestConnectionRepository {

  void connect(UUID liveUuid);

  void disconnect(UUID liveUuid);

  boolean isConnected(UUID liveUuid);

  long increaseDisconnectCount(UUID liveUuid);

  void markChecked(UUID liveUuid);

  boolean isChecked(UUID liveUuid);
}

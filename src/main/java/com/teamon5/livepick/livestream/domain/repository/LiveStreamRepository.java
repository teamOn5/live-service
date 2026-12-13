package com.teamon5.livepick.livestream.domain.repository;

import com.teamon5.livepick.livestream.domain.model.LiveStream;
import java.util.Optional;
import java.util.UUID;

public interface LiveStreamRepository {

  void save(LiveStream stream);

  Optional<LiveStream> findByLiveUuid(UUID liveUuid);

  Optional<LiveStream> findByStreamKey(String streamKey);
}

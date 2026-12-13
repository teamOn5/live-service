package com.teamon5.livepick.livereplay.domain.repository;

import com.teamon5.livepick.livereplay.domain.model.LiveReplay;
import java.util.Optional;
import java.util.UUID;

public interface LiveReplayRepository {

  void saveIfAbsent(LiveReplay replay);

  Optional<LiveReplay> findByLiveUuid(UUID liveUuid);
}

package com.teamon5.livepick.live.domain.repository;

import com.teamon5.livepick.live.domain.model.LiveOutbox;
import java.util.List;

public interface LiveOutboxRepository {

  LiveOutbox save(LiveOutbox outbox);

  List<LiveOutbox> findReady(int limit);
}

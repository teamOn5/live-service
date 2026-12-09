package com.teamon5.livepick.live.domain.repository;

import com.teamon5.livepick.live.domain.model.LiveOutbox;

public interface LiveOutboxRepository {

  LiveOutbox save(LiveOutbox outbox);
}

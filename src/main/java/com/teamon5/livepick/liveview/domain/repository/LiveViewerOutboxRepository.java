package com.teamon5.livepick.liveview.domain.repository;

import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import java.util.List;

public interface LiveViewerOutboxRepository {

  LiveViewerOutbox save(LiveViewerOutbox outbox);

  List<LiveViewerOutbox> findReady(int limit);
}

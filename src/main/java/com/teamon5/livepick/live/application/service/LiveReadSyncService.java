package com.teamon5.livepick.live.application.service;

import com.msa.common.event.live.LiveCanceledEvent;
import com.msa.common.event.live.LiveCreatedEvent;
import com.msa.common.event.live.LiveEndedEvent;
import com.msa.common.event.live.LiveStartedEvent;
import java.time.Instant;

public interface LiveReadSyncService {

  void applyCreated(LiveCreatedEvent event, String eventId, Instant occurredAt);

  void applyStarted(LiveStartedEvent event, String eventId, Instant occurredAt);

  void applyEnded(LiveEndedEvent event, String eventId, Instant occurredAt);

  void applyCanceled(LiveCanceledEvent event, String eventId, Instant occurredAt);

  void applyReady(java.util.UUID liveUuid, Instant occurredAt);
}

package com.teamon5.livepick.liveview.application.service;

import com.msa.common.event.live.LiveEnteredEvent;
import java.time.Instant;

public interface LiveAccessLogService {

  void recordEntered(String eventId, LiveEnteredEvent event, Instant occurredAt);
}

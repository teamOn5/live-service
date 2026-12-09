package com.teamon5.livepick.liveview.application.service;

import com.msa.common.event.live.LiveEnteredEvent;
import com.msa.common.event.live.LiveLeftEvent;
import com.teamon5.livepick.liveview.domain.enums.AccessAction;
import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.repository.LiveAccessLogRepository;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveAccessLogServiceImpl implements LiveAccessLogService {

  private final LiveAccessLogRepository liveAccessLogRepository;

  @Override
  public void recordEntered(String eventId, LiveEnteredEvent event, Instant occurredAt) {
    liveAccessLogRepository.append(new LiveAccessLog(eventId, event.liveId(), event.userId(),
        event.deviceId(), event.sessionId(), AccessAction.ENTER, null, occurredAt, Instant.now()));
  }

  @Override
  public void recordLeft(String eventId, LiveLeftEvent event, Instant occurredAt) {
    liveAccessLogRepository.append(new LiveAccessLog(eventId, event.liveId(), event.userId(),
        event.deviceId(), event.sessionId(), AccessAction.LEAVE, event.reason(), occurredAt,
        Instant.now()));
  }
}

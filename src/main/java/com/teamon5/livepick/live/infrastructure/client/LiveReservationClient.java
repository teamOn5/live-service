package com.teamon5.livepick.live.infrastructure.client;

import com.teamon5.livepick.livereservation.application.service.LiveReservationQueryService;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LiveReservationClient {

  private final LiveReservationQueryService liveReservationQueryService;

  public Set<UUID> findReservedLiveUuids(UUID userId) {
    return liveReservationQueryService.findReservedLiveUuids(userId);
  }
}

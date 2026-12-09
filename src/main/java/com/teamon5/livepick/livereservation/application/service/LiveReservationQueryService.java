package com.teamon5.livepick.livereservation.application.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface LiveReservationQueryService {

  Set<UUID> findReservedLiveUuids(UUID userId);

  boolean isReserved(UUID liveUuid, UUID userId);

  List<UUID> findReservedUserIds(UUID liveUuid);
}

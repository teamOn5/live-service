package com.teamon5.livepick.livereservation.domain.repository;

import java.util.List;
import java.util.UUID;

public interface LiveReservationRepository {

  List<UUID> findLiveUuidsByUserId(UUID userId);

  boolean existsByLiveUuidAndUserId(UUID liveUuid, UUID userId);
}

package com.teamon5.livepick.livereservation.domain.repository;

import com.teamon5.livepick.livereservation.domain.model.LiveReservation;
import java.util.List;
import java.util.UUID;

public interface LiveReservationRepository {

  LiveReservation save(LiveReservation reservation);

  List<UUID> findLiveUuidsByUserId(UUID userId);

  boolean existsByLiveUuidAndUserId(UUID liveUuid, UUID userId);

  boolean deleteByLiveUuidAndUserId(UUID liveUuid, UUID userId);

  List<UUID> findUserIdsByLiveUuid(UUID liveUuid);
}

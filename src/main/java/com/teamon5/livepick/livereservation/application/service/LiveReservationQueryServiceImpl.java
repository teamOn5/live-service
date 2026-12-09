package com.teamon5.livepick.livereservation.application.service;

import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LiveReservationQueryServiceImpl implements LiveReservationQueryService {

  private final LiveReservationRepository liveReservationRepository;

  @Override
  public Set<UUID> findReservedLiveUuids(UUID userId) {
    return Set.copyOf(liveReservationRepository.findLiveUuidsByUserId(userId));
  }

  @Override
  public boolean isReserved(UUID liveUuid, UUID userId) {
    return liveReservationRepository.existsByLiveUuidAndUserId(liveUuid, userId);
  }

  @Override
  public List<UUID> findReservedUserIds(UUID liveUuid) {
    return liveReservationRepository.findUserIdsByLiveUuid(liveUuid);
  }
}

package com.teamon5.livepick.livereservation.infrastructure.repository;

import com.teamon5.livepick.livereservation.domain.repository.LiveReservationRepository;
import com.teamon5.livepick.livereservation.infrastructure.mysql.repository.LiveReservationJpaRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveReservationRepositoryImpl implements LiveReservationRepository {

  private final LiveReservationJpaRepository liveReservationJpaRepository;

  @Override
  public List<UUID> findLiveUuidsByUserId(UUID userId) {
    return liveReservationJpaRepository.findLiveUuidsByUserId(userId);
  }

  @Override
  public boolean existsByLiveUuidAndUserId(UUID liveUuid, UUID userId) {
    return liveReservationJpaRepository.existsByLiveUuidAndUserId(liveUuid, userId);
  }
}

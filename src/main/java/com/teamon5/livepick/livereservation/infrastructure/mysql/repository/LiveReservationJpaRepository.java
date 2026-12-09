package com.teamon5.livepick.livereservation.infrastructure.mysql.repository;

import com.teamon5.livepick.livereservation.infrastructure.mysql.entity.LiveReservationEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LiveReservationJpaRepository extends JpaRepository<LiveReservationEntity, Long> {

  @Query("select r.liveUuid from LiveReservationEntity r where r.userId = :userId")
  List<UUID> findLiveUuidsByUserId(UUID userId);

  boolean existsByLiveUuidAndUserId(UUID liveUuid, UUID userId);

  long deleteByLiveUuidAndUserId(UUID liveUuid, UUID userId);

  @Query("select r.userId from LiveReservationEntity r where r.liveUuid = :liveUuid")
  List<UUID> findUserIdsByLiveUuid(UUID liveUuid);
}

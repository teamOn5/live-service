package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveEntity;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface LiveJpaRepository extends JpaRepository<LiveEntity, Long> {

  Optional<LiveEntity> findByLiveUuidAndDeletedAtIsNull(UUID liveUuid);

  @Query("""
      select l.status from LiveEntity l
      where l.liveUuid = :liveUuid and l.deletedAt is null
      """)
  Optional<LiveStatus> findStatusByLiveUuid(UUID liveUuid);

  @Query("""
      select count(l) > 0 from LiveEntity l
      where l.shopId = :shopId and l.status in :statuses and l.deletedAt is null
        and l.scheduledStartAt < :endAt and l.scheduledEndAt > :startAt
      """)
  boolean existsOverlappingSchedule(UUID shopId, Collection<LiveStatus> statuses,
      LocalDateTime startAt, LocalDateTime endAt);

  long countByShopIdAndStatusInAndDeletedAtIsNull(UUID shopId, Collection<LiveStatus> statuses);

  @Query("""
      select l.liveUuid from LiveEntity l
      where l.status = :status and l.deletedAt is null and l.scheduledStartAt <= :at
      """)
  List<UUID> findLiveUuidsByStatusScheduledBefore(LiveStatus status, LocalDateTime at);

  @Query("""
      select l.liveUuid from LiveEntity l
      where l.status in :statuses and l.deletedAt is null and l.scheduledEndAt < :at
      """)
  List<UUID> findLiveUuidsByStatusInScheduledEndBefore(Collection<LiveStatus> statuses,
      LocalDateTime at);

  @Query("""
      select l.liveUuid from LiveEntity l
      where l.status in :statuses and l.deletedAt is null and l.scheduledStartAt <= :at
      """)
  List<UUID> findLiveUuidsByStatusInScheduledStartBefore(Collection<LiveStatus> statuses,
      LocalDateTime at);

  @Query("""
      select count(l) from LiveEntity l
      where l.shopId = :shopId and l.status <> :excludedStatus and l.deletedAt is null
        and l.scheduledStartAt >= :from and l.scheduledStartAt < :to
      """)
  long countByScheduledStartBetween(UUID shopId, LiveStatus excludedStatus, LocalDateTime from,
      LocalDateTime to);
}

package com.teamon5.livepick.live.domain.repository;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LiveRepository {

  void save(Live live);

  Optional<Live> findByLiveUuid(UUID liveUuid);

  Optional<LiveStatus> findStatusByLiveUuid(UUID liveUuid);

  boolean existsOverlappingSchedule(UUID shopId, Collection<LiveStatus> statuses,
      LocalDateTime startAt, LocalDateTime endAt);

  long countByShopIdAndStatusIn(UUID shopId, Collection<LiveStatus> statuses);

  List<UUID> findCreatedLiveUuidsScheduledBefore(LocalDateTime at);

  List<UUID> findLiveUuidsInStatusesScheduledEndBefore(Collection<LiveStatus> statuses,
      LocalDateTime at);

  List<UUID> findLiveUuidsInStatusesScheduledStartBefore(Collection<LiveStatus> statuses,
      LocalDateTime at);

  long countByScheduledStartBetween(UUID shopId, LiveStatus excludedStatus, LocalDateTime from,
      LocalDateTime to);
}

package com.teamon5.livepick.live.infrastructure.repository;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.mapper.LiveEntityMapper;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHashtagJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHostJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveNoticeJpaRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveRepositoryImpl implements LiveRepository {

  private final LiveJpaRepository liveJpaRepository;
  private final LiveHashtagJpaRepository liveHashtagJpaRepository;
  private final LiveHostJpaRepository liveHostJpaRepository;
  private final LiveNoticeJpaRepository liveNoticeJpaRepository;

  @Override
  public void save(Live live) {
    liveJpaRepository.save(LiveEntityMapper.toEntity(live));
    liveHashtagJpaRepository.saveAll(LiveEntityMapper.toHashtagEntities(live));
    liveHostJpaRepository.saveAll(LiveEntityMapper.toHostEntities(live));
  }

  @Override
  public Optional<Live> findByLiveUuid(UUID liveUuid) {
    return liveJpaRepository.findByLiveUuidAndDeletedAtIsNull(liveUuid)
        .map(entity -> LiveEntityMapper.toDomain(entity,
            liveHashtagJpaRepository.findAllByLiveUuid(liveUuid),
            liveHostJpaRepository.findAllByLiveUuidOrderByDisplayOrder(liveUuid),
            liveNoticeJpaRepository.findAllByLiveUuid(liveUuid)));
  }

  @Override
  public Optional<LiveStatus> findStatusByLiveUuid(UUID liveUuid) {
    return liveJpaRepository.findStatusByLiveUuid(liveUuid);
  }

  @Override
  public boolean existsOverlappingSchedule(UUID shopId, Collection<LiveStatus> statuses,
      LocalDateTime startAt, LocalDateTime endAt) {
    return liveJpaRepository.existsOverlappingSchedule(shopId, statuses, startAt, endAt);
  }

  @Override
  public long countByShopIdAndStatusIn(UUID shopId, Collection<LiveStatus> statuses) {
    return liveJpaRepository.countByShopIdAndStatusInAndDeletedAtIsNull(shopId, statuses);
  }

  @Override
  public List<UUID> findCreatedLiveUuidsScheduledBefore(LocalDateTime at) {
    return liveJpaRepository.findLiveUuidsByStatusScheduledBefore(LiveStatus.CREATED, at);
  }

  @Override
  public long countByScheduledStartBetween(UUID shopId, LiveStatus excludedStatus,
      LocalDateTime from, LocalDateTime to) {
    return liveJpaRepository.countByScheduledStartBetween(shopId, excludedStatus, from, to);
  }
}

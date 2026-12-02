package com.teamon5.livepick.live.infrastructure.repository;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.live.domain.model.Live;
import com.teamon5.livepick.live.domain.repository.LiveRepository;
import com.teamon5.livepick.live.infrastructure.mysql.mapper.LiveEntityMapper;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHashtagJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveHostJpaRepository;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveJpaRepository;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveRepositoryImpl implements LiveRepository {

  private final LiveJpaRepository liveJpaRepository;
  private final LiveHashtagJpaRepository liveHashtagJpaRepository;
  private final LiveHostJpaRepository liveHostJpaRepository;

  @Override
  public void save(Live live) {
    liveJpaRepository.save(LiveEntityMapper.toEntity(live));
    liveHashtagJpaRepository.saveAll(LiveEntityMapper.toHashtagEntities(live));
    liveHostJpaRepository.saveAll(LiveEntityMapper.toHostEntities(live));
  }

  @Override
  public boolean existsOverlappingSchedule(UUID shopId, Collection<LiveStatus> statuses,
      LocalDateTime startAt, LocalDateTime endAt) {
    return liveJpaRepository.existsOverlappingSchedule(shopId, statuses, startAt, endAt);
  }

  @Override
  public long countByShopIdAndStatus(UUID shopId, LiveStatus status) {
    return liveJpaRepository.countByShopIdAndStatusAndDeletedAtIsNull(shopId, status);
  }

  @Override
  public long countByScheduledStartBetween(UUID shopId, LiveStatus excludedStatus,
      LocalDateTime from, LocalDateTime to) {
    return liveJpaRepository.countByScheduledStartBetween(shopId, excludedStatus, from, to);
  }
}

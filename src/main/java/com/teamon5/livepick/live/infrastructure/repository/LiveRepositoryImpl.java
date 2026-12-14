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
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class LiveRepositoryImpl implements LiveRepository {

  private final LiveJpaRepository liveJpaRepository;
  private final LiveHashtagJpaRepository liveHashtagJpaRepository;
  private final LiveHostJpaRepository liveHostJpaRepository;
  private final LiveNoticeJpaRepository liveNoticeJpaRepository;

  // 기존 해시태그·호스트를 지운 뒤 flush해야 같은 태그의 재삽입이 유니크 제약에 걸리지 않는다.
  @Override
  @Transactional
  public void save(Live live) {
    liveJpaRepository.save(LiveEntityMapper.toEntity(live));
    liveHashtagJpaRepository.deleteAllByLiveUuid(live.getLiveUuid());
    liveHostJpaRepository.deleteAllByLiveUuid(live.getLiveUuid());
    liveHashtagJpaRepository.flush();
    liveHostJpaRepository.flush();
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
  public List<UUID> findLiveUuidsInStatusesScheduledEndBefore(Collection<LiveStatus> statuses,
      LocalDateTime at) {
    return liveJpaRepository.findLiveUuidsByStatusInScheduledEndBefore(statuses, at);
  }

  @Override
  public List<UUID> findLiveUuidsInStatusesScheduledStartBefore(Collection<LiveStatus> statuses,
      LocalDateTime at) {
    return liveJpaRepository.findLiveUuidsByStatusInScheduledStartBefore(statuses, at);
  }

  @Override
  public long countByScheduledStartBetween(UUID shopId, LiveStatus excludedStatus,
      LocalDateTime from, LocalDateTime to) {
    return liveJpaRepository.countByScheduledStartBetween(shopId, excludedStatus, from, to);
  }
}

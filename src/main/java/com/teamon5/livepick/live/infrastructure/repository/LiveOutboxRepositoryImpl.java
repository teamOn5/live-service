package com.teamon5.livepick.live.infrastructure.repository;

import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import com.teamon5.livepick.live.domain.model.LiveOutbox;
import com.teamon5.livepick.live.domain.repository.LiveOutboxRepository;
import com.teamon5.livepick.live.infrastructure.mysql.mapper.LiveOutboxEntityMapper;
import com.teamon5.livepick.live.infrastructure.mysql.repository.LiveOutboxJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveOutboxRepositoryImpl implements LiveOutboxRepository {

  private final LiveOutboxJpaRepository liveOutboxJpaRepository;

  @Override
  public LiveOutbox save(LiveOutbox outbox) {
    return LiveOutboxEntityMapper.toDomain(liveOutboxJpaRepository.save(
        LiveOutboxEntityMapper.toEntity(outbox)));
  }

  @Override
  public List<LiveOutbox> findReady(int limit) {
    return liveOutboxJpaRepository
        .findByStatusOrderByIdAsc(LiveOutboxStatus.READY, PageRequest.of(0, limit))
        .stream()
        .map(LiveOutboxEntityMapper::toDomain)
        .toList();
  }
}

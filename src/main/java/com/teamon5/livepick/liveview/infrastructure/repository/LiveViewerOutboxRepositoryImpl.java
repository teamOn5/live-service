package com.teamon5.livepick.liveview.infrastructure.repository;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.domain.model.LiveViewerOutbox;
import com.teamon5.livepick.liveview.domain.repository.LiveViewerOutboxRepository;
import com.teamon5.livepick.liveview.infrastructure.mysql.mapper.LiveViewerOutboxEntityMapper;
import com.teamon5.livepick.liveview.infrastructure.mysql.repository.LiveViewerOutboxJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveViewerOutboxRepositoryImpl implements LiveViewerOutboxRepository {

  private final LiveViewerOutboxJpaRepository liveViewerOutboxJpaRepository;

  @Override
  public LiveViewerOutbox save(LiveViewerOutbox outbox) {
    return LiveViewerOutboxEntityMapper.toDomain(liveViewerOutboxJpaRepository.save(
        LiveViewerOutboxEntityMapper.toEntity(outbox)));
  }

  @Override
  public List<LiveViewerOutbox> findReady(int limit) {
    return liveViewerOutboxJpaRepository
        .findByStatusOrderByIdAsc(OutboxStatus.READY, PageRequest.of(0, limit))
        .stream()
        .map(LiveViewerOutboxEntityMapper::toDomain)
        .toList();
  }
}

package com.teamon5.livepick.livereplay.infrastructure.repository;

import com.teamon5.livepick.livereplay.domain.model.LiveReplay;
import com.teamon5.livepick.livereplay.domain.repository.LiveReplayRepository;
import com.teamon5.livepick.livereplay.infrastructure.mysql.mapper.LiveReplayEntityMapper;
import com.teamon5.livepick.livereplay.infrastructure.mysql.repository.LiveReplayJpaRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveReplayRepositoryImpl implements LiveReplayRepository {

  private final LiveReplayJpaRepository liveReplayJpaRepository;

  // live_uuid 유니크 제약으로 같은 방송의 replay가 두 번 생기지 않게 한다.
  // 충돌은 다른 콜백이 먼저 만든 것이므로 예외를 삼킨다.
  @Override
  public void saveIfAbsent(LiveReplay replay) {
    try {
      liveReplayJpaRepository.save(LiveReplayEntityMapper.toEntity(replay));
    } catch (DataIntegrityViolationException e) {
      // 이미 생성된 replay
    }
  }

  @Override
  public Optional<LiveReplay> findByLiveUuid(UUID liveUuid) {
    return liveReplayJpaRepository.findByLiveUuid(liveUuid)
        .map(LiveReplayEntityMapper::toDomain);
  }
}

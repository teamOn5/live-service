package com.teamon5.livepick.livestream.infrastructure.repository;

import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import com.teamon5.livepick.livestream.infrastructure.mysql.mapper.LiveStreamEntityMapper;
import com.teamon5.livepick.livestream.infrastructure.mysql.repository.LiveStreamJpaRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveStreamRepositoryImpl implements LiveStreamRepository {

  private final LiveStreamJpaRepository liveStreamJpaRepository;

  @Override
  public void save(LiveStream stream) {
    liveStreamJpaRepository.save(LiveStreamEntityMapper.toEntity(stream));
  }

  @Override
  public Optional<LiveStream> findByLiveUuid(UUID liveUuid) {
    return liveStreamJpaRepository.findByLiveUuid(liveUuid)
        .map(LiveStreamEntityMapper::toDomain);
  }

  @Override
  public Optional<LiveStream> findByStreamKey(String streamKey) {
    return liveStreamJpaRepository.findByStreamKey(streamKey)
        .map(LiveStreamEntityMapper::toDomain);
  }
}

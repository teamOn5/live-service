package com.teamon5.livepick.livestream.infrastructure.mysql.repository;

import com.teamon5.livepick.livestream.infrastructure.mysql.entity.LiveStreamEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveStreamJpaRepository extends JpaRepository<LiveStreamEntity, Long> {

  Optional<LiveStreamEntity> findByLiveUuid(UUID liveUuid);

  Optional<LiveStreamEntity> findByStreamKey(String streamKey);
}

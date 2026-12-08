package com.teamon5.livepick.livereplay.infrastructure.mysql.repository;

import com.teamon5.livepick.livereplay.infrastructure.mysql.entity.LiveReplayEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveReplayJpaRepository extends JpaRepository<LiveReplayEntity, Long> {

  Optional<LiveReplayEntity> findByLiveUuid(UUID liveUuid);
}

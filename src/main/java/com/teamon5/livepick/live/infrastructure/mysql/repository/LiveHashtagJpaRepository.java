package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHashtagEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveHashtagJpaRepository extends JpaRepository<LiveHashtagEntity, Long> {

  List<LiveHashtagEntity> findAllByLiveUuid(UUID liveUuid);

  void deleteAllByLiveUuid(UUID liveUuid);
}

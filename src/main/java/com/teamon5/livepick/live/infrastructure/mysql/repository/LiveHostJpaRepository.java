package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHostEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveHostJpaRepository extends JpaRepository<LiveHostEntity, Long> {

  List<LiveHostEntity> findAllByLiveUuidOrderByDisplayOrder(UUID liveUuid);

  void deleteAllByLiveUuid(UUID liveUuid);
}

package com.teamon5.livepick.liveproduct.infrastructure.mysql.repository;

import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveProductJpaRepository extends JpaRepository<LiveProductEntity, Long> {

  List<LiveProductEntity> findByLiveUuid(UUID liveUuid);
}

package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.domain.enums.LiveOutboxStatus;
import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveOutboxEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveOutboxJpaRepository extends JpaRepository<LiveOutboxEntity, Long> {

  List<LiveOutboxEntity> findByStatusOrderByIdAsc(LiveOutboxStatus status, Pageable pageable);
}

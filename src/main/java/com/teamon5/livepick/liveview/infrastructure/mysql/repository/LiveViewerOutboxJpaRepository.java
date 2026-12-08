package com.teamon5.livepick.liveview.infrastructure.mysql.repository;

import com.teamon5.livepick.liveview.domain.enums.OutboxStatus;
import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewerOutboxEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveViewerOutboxJpaRepository extends JpaRepository<LiveViewerOutboxEntity, Long> {

  List<LiveViewerOutboxEntity> findByStatusOrderByIdAsc(OutboxStatus status, Pageable pageable);
}

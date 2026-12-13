package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveNoticeEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveNoticeJpaRepository extends JpaRepository<LiveNoticeEntity, Long> {

  List<LiveNoticeEntity> findAllByLiveUuid(UUID liveUuid);
}

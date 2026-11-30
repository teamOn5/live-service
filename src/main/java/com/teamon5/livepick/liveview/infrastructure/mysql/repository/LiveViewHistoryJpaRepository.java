package com.teamon5.livepick.liveview.infrastructure.mysql.repository;

import com.teamon5.livepick.liveview.infrastructure.mysql.entity.LiveViewHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveViewHistoryJpaRepository extends JpaRepository<LiveViewHistoryEntity, Long> {}

package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveOutboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveOutboxJpaRepository extends JpaRepository<LiveOutboxEntity, Long> {
}

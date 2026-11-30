package com.teamon5.livepick.livestatistics.infrastructure.mysql.repository;

import com.teamon5.livepick.livestatistics.infrastructure.mysql.entity.LiveStatsEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveStatsJpaRepository extends JpaRepository<LiveStatsEntity, UUID> {}

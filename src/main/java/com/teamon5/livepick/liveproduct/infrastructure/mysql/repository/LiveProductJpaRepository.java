package com.teamon5.livepick.liveproduct.infrastructure.mysql.repository;

import com.teamon5.livepick.liveproduct.infrastructure.mysql.entity.LiveProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveProductJpaRepository extends JpaRepository<LiveProductEntity, Long> {}

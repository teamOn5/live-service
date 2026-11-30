package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveHostEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveHostJpaRepository extends JpaRepository<LiveHostEntity, Long> {}

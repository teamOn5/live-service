package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveJpaRepository extends JpaRepository<LiveEntity, Long> {}

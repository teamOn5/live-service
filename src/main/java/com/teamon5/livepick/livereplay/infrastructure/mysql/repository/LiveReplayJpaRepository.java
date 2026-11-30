package com.teamon5.livepick.livereplay.infrastructure.mysql.repository;

import com.teamon5.livepick.livereplay.infrastructure.mysql.entity.LiveReplayEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveReplayJpaRepository extends JpaRepository<LiveReplayEntity, Long> {}

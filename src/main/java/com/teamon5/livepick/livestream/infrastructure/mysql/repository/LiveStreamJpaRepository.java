package com.teamon5.livepick.livestream.infrastructure.mysql.repository;

import com.teamon5.livepick.livestream.infrastructure.mysql.entity.LiveStreamEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveStreamJpaRepository extends JpaRepository<LiveStreamEntity, Long> {}

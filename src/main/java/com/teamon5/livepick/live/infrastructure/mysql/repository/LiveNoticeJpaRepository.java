package com.teamon5.livepick.live.infrastructure.mysql.repository;

import com.teamon5.livepick.live.infrastructure.mysql.entity.LiveNoticeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LiveNoticeJpaRepository extends JpaRepository<LiveNoticeEntity, Long> {}

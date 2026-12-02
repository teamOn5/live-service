package com.teamon5.livepick.media.infrastructure.mysql.repository;

import com.teamon5.livepick.media.infrastructure.mysql.entity.MediaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaJpaRepository extends JpaRepository<MediaEntity, Long> {}

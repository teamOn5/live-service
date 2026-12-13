package com.teamon5.livepick.livereplay.infrastructure.mysql.repository;

import com.teamon5.livepick.livereplay.infrastructure.mysql.entity.RecordingSegmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecordingSegmentJpaRepository extends JpaRepository<RecordingSegmentEntity, Long> {}

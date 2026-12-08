package com.teamon5.livepick.livereplay.infrastructure.mysql.mapper;

import com.teamon5.livepick.livereplay.domain.model.RecordingSegment;
import com.teamon5.livepick.livereplay.infrastructure.mysql.entity.RecordingSegmentEntity;

public final class RecordingSegmentEntityMapper {

  private RecordingSegmentEntityMapper() {
  }

  public static RecordingSegmentEntity toEntity(RecordingSegment segment) {
    return new RecordingSegmentEntity(segment.getLiveUuid(), segment.getFilePath(),
        segment.getRecordedAt());
  }
}

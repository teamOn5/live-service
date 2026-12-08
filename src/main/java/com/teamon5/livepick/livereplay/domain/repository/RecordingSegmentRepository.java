package com.teamon5.livepick.livereplay.domain.repository;

import com.teamon5.livepick.livereplay.domain.model.RecordingSegment;

public interface RecordingSegmentRepository {

  void saveIfAbsent(RecordingSegment segment);
}

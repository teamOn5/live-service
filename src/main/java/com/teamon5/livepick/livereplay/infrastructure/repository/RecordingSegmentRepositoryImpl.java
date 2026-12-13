package com.teamon5.livepick.livereplay.infrastructure.repository;

import com.teamon5.livepick.livereplay.domain.model.RecordingSegment;
import com.teamon5.livepick.livereplay.domain.repository.RecordingSegmentRepository;
import com.teamon5.livepick.livereplay.infrastructure.mysql.mapper.RecordingSegmentEntityMapper;
import com.teamon5.livepick.livereplay.infrastructure.mysql.repository.RecordingSegmentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class RecordingSegmentRepositoryImpl implements RecordingSegmentRepository {

  private final RecordingSegmentJpaRepository recordingSegmentJpaRepository;

  // nginx on_record_done 재전송에 대비해 file_path 유니크 제약으로 같은 파일을 한 번만 기록한다.
  @Override
  public void saveIfAbsent(RecordingSegment segment) {
    try {
      recordingSegmentJpaRepository.save(RecordingSegmentEntityMapper.toEntity(segment));
    } catch (DataIntegrityViolationException e) {
      // 이미 기록된 녹화 파일
    }
  }
}

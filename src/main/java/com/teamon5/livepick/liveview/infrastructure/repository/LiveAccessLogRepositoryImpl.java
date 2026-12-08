package com.teamon5.livepick.liveview.infrastructure.repository;

import com.teamon5.livepick.liveview.domain.model.LiveAccessLog;
import com.teamon5.livepick.liveview.domain.repository.LiveAccessLogRepository;
import com.teamon5.livepick.liveview.infrastructure.mongodb.mapper.LiveViewDocumentMapper;
import com.teamon5.livepick.liveview.infrastructure.mongodb.repository.LiveAccessLogMongoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LiveAccessLogRepositoryImpl implements LiveAccessLogRepository {

  private final LiveAccessLogMongoRepository liveAccessLogMongoRepository;

  @Override
  public void append(LiveAccessLog log) {
    try {
      liveAccessLogMongoRepository.insert(LiveViewDocumentMapper.toDocument(log));
    } catch (DuplicateKeyException e) {
      // 이미 기록된 이벤트를 다시 받은 경우다. 같은 결과이므로 무시한다.
    }
  }
}

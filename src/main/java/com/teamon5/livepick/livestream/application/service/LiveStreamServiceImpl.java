package com.teamon5.livepick.livestream.application.service;

import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveStreamServiceImpl implements LiveStreamService {

  private static final String STREAM_KEY_PREFIX = "sk_";

  private final LiveStreamRepository liveStreamRepository;
  private final LiveStreamProperties liveStreamProperties;

  @Override
  public LiveStreamResult create(UUID liveUuid) {
    LiveStream stream = LiveStream.create(liveUuid, generateStreamKey(),
        liveStreamProperties.ingestUrl(), null, null);
    liveStreamRepository.save(stream);
    return new LiveStreamResult(stream.getStreamKey(), stream.getIngestUrl());
  }

  private String generateStreamKey() {
    return STREAM_KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
  }
}

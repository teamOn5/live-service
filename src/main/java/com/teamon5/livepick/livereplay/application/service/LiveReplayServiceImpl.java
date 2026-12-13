package com.teamon5.livepick.livereplay.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;
import com.teamon5.livepick.livereplay.domain.model.LiveReplay;
import com.teamon5.livepick.livereplay.domain.model.RecordingSegment;
import com.teamon5.livepick.livereplay.domain.repository.LiveReplayRepository;
import com.teamon5.livepick.livereplay.domain.repository.RecordingSegmentRepository;
import com.teamon5.livepick.livestream.application.service.LiveStreamService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveReplayServiceImpl implements LiveReplayService {

  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");

  private final LiveStreamService liveStreamService;
  private final LiveReplayRepository liveReplayRepository;
  private final RecordingSegmentRepository recordingSegmentRepository;

  @Override
  public LiveReplayResult acceptRecording(String callbackToken, String streamKey,
      String recordingPath) {
    UUID liveUuid = liveStreamService.findLiveUuidByStreamKey(callbackToken, streamKey);
    LocalDateTime now = LocalDateTime.now(LIVE_ZONE);
    recordingSegmentRepository.saveIfAbsent(RecordingSegment.create(liveUuid, recordingPath, now));
    liveReplayRepository.saveIfAbsent(LiveReplay.create(liveUuid, now));
    LiveReplay replay = liveReplayRepository.findByLiveUuid(liveUuid)
        .orElseThrow(() -> new BusinessException(CommonErrorCode.INTERNAL_SERVER_ERROR));
    return new LiveReplayResult(liveUuid, replay.getStatus());
  }
}

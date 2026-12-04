package com.teamon5.livepick.livestream.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import com.teamon5.livepick.livestream.domain.exception.LiveStreamErrorCode;
import com.teamon5.livepick.livestream.domain.model.LiveStream;
import com.teamon5.livepick.livestream.domain.repository.IngestConnectionRepository;
import com.teamon5.livepick.livestream.domain.repository.LiveStreamRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveStreamServiceImpl implements LiveStreamService {

  private static final String STREAM_KEY_PREFIX = "sk_";
  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");
  private static final Set<LiveStatus> PUBLISHABLE_STATUSES =
      EnumSet.of(LiveStatus.CREATED, LiveStatus.RUNNING, LiveStatus.PAUSED);

  private final LiveStreamRepository liveStreamRepository;
  private final IngestConnectionRepository ingestConnectionRepository;
  private final LiveStreamProperties liveStreamProperties;
  private final LiveQueryService liveQueryService;
  private final LiveCommandService liveCommandService;

  @Override
  public LiveStreamResult create(UUID liveUuid) {
    LiveStream stream = LiveStream.create(liveUuid, generateStreamKey(),
        liveStreamProperties.ingestUrl(), playbackUrl(liveUuid), null);
    liveStreamRepository.save(stream);
    return new LiveStreamResult(stream.getStreamKey(), stream.getIngestUrl());
  }

  // 재생 주소에 송출 키가 드러나지 않도록, 키로 들어온 송출을 방송 ID 이름으로 중계시킨다.
  // Nginx-RTMP는 on_publish 응답의 Location이 rtmp://로 시작하면 그 주소로 push한다.
  @Override
  public String authorizePublish(String callbackToken, String streamKey) {
    validateCallbackToken(callbackToken);
    LiveStream stream = findByStreamKey(streamKey);
    UUID liveUuid = stream.getLiveUuid();
    resumeIfPaused(liveUuid, validatePublishable(liveUuid));
    recordIngestChecked(stream);
    ingestConnectionRepository.connect(liveUuid);
    return liveStreamProperties.relayUrl() + "/" + liveUuid;
  }

  private void validateCallbackToken(String callbackToken) {
    String expected = liveStreamProperties.callbackToken();
    if (callbackToken == null || expected == null || expected.isEmpty()
        || !MessageDigest.isEqual(callbackToken.getBytes(StandardCharsets.UTF_8),
        expected.getBytes(StandardCharsets.UTF_8))) {
      throw new BusinessException(CommonErrorCode.FORBIDDEN);
    }
  }

  private LiveStream findByStreamKey(String streamKey) {
    return liveStreamRepository.findByStreamKey(streamKey)
        .orElseThrow(() -> new BusinessException(LiveStreamErrorCode.STREAM_KEY_NOT_FOUND));
  }

  private void recordIngestChecked(LiveStream stream) {
    if (stream.markIngestChecked(LocalDateTime.now(LIVE_ZONE))) {
      liveStreamRepository.save(stream);
    }
  }

  private LiveStatus validatePublishable(UUID liveUuid) {
    LiveStatus status = liveQueryService.getStatus(liveUuid);
    validatePublishableStatus(status);
    return status;
  }

  private void validatePublishableStatus(LiveStatus status) {
    if (!PUBLISHABLE_STATUSES.contains(status)) {
      throw new BusinessException(LiveStreamErrorCode.LIVE_NOT_PUBLISHABLE);
    }
  }

  private void resumeIfPaused(UUID liveUuid, LiveStatus status) {
    if (status == LiveStatus.PAUSED) {
      liveCommandService.resume(liveUuid);
    }
  }

  private String generateStreamKey() {
    return STREAM_KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
  }

  private String playbackUrl(UUID liveUuid) {
    return liveStreamProperties.playbackUrl() + "/" + liveUuid + ".m3u8";
  }
}

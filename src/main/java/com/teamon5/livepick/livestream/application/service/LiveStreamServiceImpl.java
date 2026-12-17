package com.teamon5.livepick.livestream.application.service;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.application.service.LiveCommandService;
import com.teamon5.livepick.live.application.service.LiveQueryService;
import com.teamon5.livepick.live.application.service.LiveReadSyncService;
import com.teamon5.livepick.live.application.service.ShopPermissionService;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LiveStreamServiceImpl implements LiveStreamService {

  private static final String STREAM_KEY_PREFIX = "sk_";
  private static final ZoneId LIVE_ZONE = ZoneId.of("Asia/Seoul");
  private static final Set<LiveStatus> PUBLISHABLE_STATUSES =
      EnumSet.of(LiveStatus.CREATED, LiveStatus.READY, LiveStatus.RUNNING, LiveStatus.PAUSED);
  private static final int MAX_DISCONNECTS = 3;
  private static final Pattern PREVIEW_URI =
      Pattern.compile("^/preview/hls/([0-9a-fA-F-]{36})[-.]");

  private final LiveStreamRepository liveStreamRepository;
  private final IngestConnectionRepository ingestConnectionRepository;
  private final LiveStreamProperties liveStreamProperties;
  private final LiveQueryService liveQueryService;
  private final LiveCommandService liveCommandService;
  private final LiveReadSyncService liveReadSyncService;
  private final ShopPermissionService shopPermissionService;

  @Override
  public void create(UUID liveUuid) {
    liveStreamRepository.save(LiveStream.create(liveUuid, generateStreamKey(),
        liveStreamProperties.ingestUrl(), playbackUrl(liveUuid), null));
  }

  @Override
  public LivePreflightResult preflight(ShopLiveResult live) {
    validatePublishableStatus(live.status());
    LiveStream stream = liveStreamRepository.findByLiveUuid(live.liveId())
        .orElseThrow(() -> new BusinessException(LiveStreamErrorCode.STREAM_KEY_NOT_FOUND));
    boolean connected = ingestConnectionRepository.isConnected(live.liveId());
    PreflightBlockedReason blockedReason =
        blockedReason(live, connected, LocalDateTime.now(LIVE_ZONE));
    boolean canStart = live.status().isWaiting() && blockedReason == null;
    return new LivePreflightResult(live.liveId(), live.status(), live.scheduledStartAt(),
        stream.getStreamKey(), stream.getIngestUrl(), connected, canStart, blockedReason,
        previewPlaybackUrlFor(live.status(), live.liveId(), connected));
  }

  @Override
  public String previewPlaybackUrl(UUID liveUuid, LiveStatus status) {
    boolean connected = !status.isWaiting() && ingestConnectionRepository.isConnected(liveUuid);
    return previewPlaybackUrlFor(status, liveUuid, connected);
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
    markIngestCheckedIfShopActive(liveUuid);
    return liveStreamProperties.relayUrl() + "/" + liveUuid;
  }

  // on_update 콜백. 송출 중이라는 신호로 연결 기록의 TTL을 늘린다.
  // 4xx로 응답하면 Nginx-RTMP가 송출을 끊으므로, 그사이 종료·취소된 방송의 송출도 여기서 끊긴다.
  @Override
  public void keepPublish(String callbackToken, String streamKey) {
    validateCallbackToken(callbackToken);
    UUID liveUuid = findByStreamKey(streamKey).getLiveUuid();
    validatePublishable(liveUuid);
    ingestConnectionRepository.connect(liveUuid);
    markIngestCheckedIfShopActive(liveUuid);
  }

  // 예정 시각이 지난 대기 라이브 중 송출 점검이 살아 있는 것만 준비됨으로 바꾼다.
  // 점검 기록이 없으면 다음 주기에 다시 본다. 다른 요청이 먼저 상태를 바꾼 경우는 건너뛴다.
  @Override
  public void markReadyLives(LocalDateTime now) {
    for (UUID liveUuid : liveQueryService.findCreatedLiveUuidsScheduledBefore(now)) {
      if (ingestConnectionRepository.isChecked(liveUuid)) {
        markReady(liveUuid);
      }
    }
  }

  private void markReady(UUID liveUuid) {
    try {
      liveCommandService.ready(liveUuid);
      liveReadSyncService.applyReady(liveUuid, java.time.Instant.now());
    } catch (BusinessException e) {
      // 상태 전이 충돌(LIVE4091)은 다른 요청이 이미 처리했다는 뜻이므로 무시한다.
    }
  }

  // 쇼핑몰이 정지되면 사전 점검이 막는 것과 같은 기준으로 점검 기록을 남기지 않는다.
  private void markIngestCheckedIfShopActive(UUID liveUuid) {
    if (!liveQueryService.getShopLive(liveUuid).shopSuspended()) {
      ingestConnectionRepository.markChecked(liveUuid);
    }
  }

  @Override
  public void endPublish(String callbackToken, String streamKey) {
    validateCallbackToken(callbackToken);
    UUID liveUuid = findByStreamKey(streamKey).getLiveUuid();
    ingestConnectionRepository.disconnect(liveUuid);
    if (liveQueryService.getStatus(liveUuid) == LiveStatus.RUNNING) {
      pauseOrEnd(liveUuid);
    }
  }

  @Override
  public UUID findLiveUuidByStreamKey(String callbackToken, String streamKey) {
    validateCallbackToken(callbackToken);
    return findByStreamKey(streamKey).getLiveUuid();
  }

  // Nginx auth_request는 2xx만 통과시키고 401·403 외의 응답은 500으로 바꾸므로, 거절은 모두 403으로 한다.
  @Override
  public void authorizePreview(String originalUri, UUID userId) {
    if (userId == null) {
      throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
    }
    UUID shopId = findPreviewShopId(originalUri);
    shopPermissionService.validateWritable(shopId, userId);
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

  // 재접속해도 끊김 횟수는 초기화하지 않는다. 방송 중 누적 3번째 끊김에서 종료한다.
  private void pauseOrEnd(UUID liveUuid) {
    if (ingestConnectionRepository.increaseDisconnectCount(liveUuid) >= MAX_DISCONNECTS) {
      liveCommandService.endByDisconnect(liveUuid);
      return;
    }
    liveCommandService.pause(liveUuid);
  }

  private UUID findPreviewShopId(String originalUri) {
    Matcher matcher = PREVIEW_URI.matcher(originalUri == null ? "" : originalUri);
    if (!matcher.find()) {
      throw new BusinessException(CommonErrorCode.FORBIDDEN);
    }
    try {
      return liveQueryService.getShopLive(UUID.fromString(matcher.group(1))).shopId();
    } catch (IllegalArgumentException | BusinessException e) {
      throw new BusinessException(CommonErrorCode.FORBIDDEN);
    }
  }

  private PreflightBlockedReason blockedReason(ShopLiveResult live, boolean connected,
      LocalDateTime now) {
    if (live.shopSuspended()) {
      return PreflightBlockedReason.SHOP_SUSPENDED;
    }
    if (now.isBefore(live.scheduledStartAt())) {
      return PreflightBlockedReason.BEFORE_SCHEDULED_START;
    }
    if (!connected) {
      return PreflightBlockedReason.INGEST_NOT_CONNECTED;
    }
    return null;
  }

  private String generateStreamKey() {
    return STREAM_KEY_PREFIX + UUID.randomUUID().toString().replace("-", "");
  }

  private String playbackUrl(UUID liveUuid) {
    return liveStreamProperties.playbackUrl() + "/" + liveUuid + ".m3u8";
  }

  // 방송 시작 전에는 판매자가 OBS를 켜기 전에도 미리보기 화면을 띄워 두고 기다릴 수 있게 항상 준다.
  // 방송 시작 뒤에는 송출이 연결됐을 때만 준다. 시작 가능 여부와는 따로 판단한다.
  private String previewPlaybackUrlFor(LiveStatus status, UUID liveUuid, boolean connected) {
    if (status.isWaiting() || connected) {
      return previewPlaybackUrl(liveUuid);
    }
    return null;
  }

  private String previewPlaybackUrl(UUID liveUuid) {
    return liveStreamProperties.previewPlaybackUrl() + "/" + liveUuid + ".m3u8";
  }
}

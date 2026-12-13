package com.teamon5.livepick.livestream.application.service;

import com.teamon5.livepick.live.application.dto.ShopLiveResult;
import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.application.dto.LivePreflightResult;
import java.time.LocalDateTime;
import java.util.UUID;

public interface LiveStreamService {

  void create(UUID liveUuid);

  LivePreflightResult preflight(ShopLiveResult live);

  String previewPlaybackUrl(UUID liveUuid, LiveStatus status);

  String authorizePublish(String callbackToken, String streamKey);

  void keepPublish(String callbackToken, String streamKey);

  void endPublish(String callbackToken, String streamKey);

  UUID findLiveUuidByStreamKey(String callbackToken, String streamKey);

  void authorizePreview(String originalUri, UUID userId);

  void markReadyLives(LocalDateTime now);
}

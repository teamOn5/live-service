package com.teamon5.livepick.livestream.application.service;

import com.teamon5.livepick.livestream.application.dto.LiveStreamResult;
import java.util.UUID;

public interface LiveStreamService {

  LiveStreamResult create(UUID liveUuid);

  String authorizePublish(String callbackToken, String streamKey);

  void keepPublish(String callbackToken, String streamKey);

  void endPublish(String callbackToken, String streamKey);
}

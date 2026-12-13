package com.teamon5.livepick.livestream.application.client;

import com.teamon5.livepick.livestream.domain.enums.LiveRealtimeAudience;
import java.util.UUID;

public interface LiveRealtimePublisher {

  void publish(UUID liveUuid, LiveRealtimeAudience audience, String type, Object payload);
}

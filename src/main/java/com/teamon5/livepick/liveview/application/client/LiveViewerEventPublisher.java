package com.teamon5.livepick.liveview.application.client;

import com.msa.common.event.live.LiveEnteredEvent;

public interface LiveViewerEventPublisher {

  void publishEntered(LiveEnteredEvent event);
}

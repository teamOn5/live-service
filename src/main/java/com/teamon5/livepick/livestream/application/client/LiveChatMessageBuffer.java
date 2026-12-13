package com.teamon5.livepick.livestream.application.client;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;

public interface LiveChatMessageBuffer {

  void append(LiveChatMessage message);
}

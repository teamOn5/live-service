package com.teamon5.livepick.livestream.application.service;

import com.teamon5.livepick.livestream.application.dto.LiveChatHistory;
import java.util.UUID;

public interface LiveChatMessageService {

  LiveChatHistory getHistory(UUID liveUuid, UUID beforeMessageUuid, int size);
}

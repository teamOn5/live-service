package com.teamon5.livepick.livestream.application.service;

import com.teamon5.livepick.livestream.application.dto.LiveChatReceipt;
import com.teamon5.livepick.livestream.application.dto.LiveChatSendCommand;

public interface LiveChatMessageCommandService {

  LiveChatReceipt send(LiveChatSendCommand command);
}

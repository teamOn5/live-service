package com.teamon5.livepick.livestream.presentation.dto;

import com.teamon5.livepick.livestream.application.dto.LiveChatReceipt;
import java.time.Instant;
import java.util.UUID;

public record LiveChatMessageSendResponse(UUID messageId, Instant createdAt) {

  public static LiveChatMessageSendResponse from(LiveChatReceipt receipt) {
    return new LiveChatMessageSendResponse(receipt.messageId(), receipt.createdAt());
  }
}

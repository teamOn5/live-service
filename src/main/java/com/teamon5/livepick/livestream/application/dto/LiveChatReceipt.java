package com.teamon5.livepick.livestream.application.dto;

import java.time.Instant;
import java.util.UUID;

public record LiveChatReceipt(UUID messageId, Instant createdAt) {}

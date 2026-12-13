package com.teamon5.livepick.livestream.application.dto;

import java.util.UUID;

public record LiveChatSendCommand(UUID liveUuid, UUID userId, String content) {}

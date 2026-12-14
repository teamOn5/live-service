package com.teamon5.livepick.livestream.application.dto;

import com.teamon5.livepick.livestream.domain.enums.ChatSenderRole;
import java.util.UUID;

public record LiveChatSendCommand(UUID liveUuid, UUID userId, String content,
    ChatSenderRole role, boolean pinned) {}

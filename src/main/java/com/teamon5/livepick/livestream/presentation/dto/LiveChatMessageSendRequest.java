package com.teamon5.livepick.livestream.presentation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LiveChatMessageSendRequest(@NotBlank @Size(max = 100) String content, boolean pinned) {}

package com.teamon5.livepick.livestream.application.dto;

import com.teamon5.livepick.livestream.domain.model.LiveChatMessage;
import java.util.List;

public record LiveChatHistory(List<LiveChatMessage> messages, boolean hasMore) {}

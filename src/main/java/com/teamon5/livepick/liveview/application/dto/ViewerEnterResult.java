package com.teamon5.livepick.liveview.application.dto;

import java.util.UUID;

public record ViewerEnterResult(UUID sessionId, long viewerCount) {
}

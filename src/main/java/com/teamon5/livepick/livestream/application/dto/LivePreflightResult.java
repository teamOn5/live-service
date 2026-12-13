package com.teamon5.livepick.livestream.application.dto;

import com.teamon5.livepick.live.domain.enums.LiveStatus;
import com.teamon5.livepick.livestream.domain.enums.PreflightBlockedReason;
import java.time.LocalDateTime;
import java.util.UUID;

public record LivePreflightResult(
    UUID liveId,
    LiveStatus status,
    LocalDateTime scheduledStartAt,
    String streamKey,
    String ingestUrl,
    boolean ingestConnected,
    boolean canStart,
    PreflightBlockedReason blockedReason,
    String previewPlaybackUrl) {
}

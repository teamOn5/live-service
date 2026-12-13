package com.teamon5.livepick.livereplay.application.dto;

import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.util.UUID;

public record LiveReplayResult(UUID liveUuid, ReplayStatus replayStatus) {
}

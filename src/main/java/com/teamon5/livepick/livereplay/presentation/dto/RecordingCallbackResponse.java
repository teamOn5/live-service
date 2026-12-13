package com.teamon5.livepick.livereplay.presentation.dto;

import com.teamon5.livepick.livereplay.application.dto.LiveReplayResult;
import com.teamon5.livepick.livereplay.domain.enums.ReplayStatus;
import java.util.UUID;

public record RecordingCallbackResponse(UUID liveId, ReplayStatus replayStatus) {

  public static RecordingCallbackResponse from(LiveReplayResult result) {
    return new RecordingCallbackResponse(result.liveUuid(), result.replayStatus());
  }
}

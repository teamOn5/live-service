package com.teamon5.livepick.liveview.presentation.dto;

import com.teamon5.livepick.liveview.application.dto.ViewerEnterResult;
import java.util.UUID;

public record ViewerEnterResponse(UUID sessionId, long viewerCount) {

  public static ViewerEnterResponse from(ViewerEnterResult result) {
    return new ViewerEnterResponse(result.sessionId(), result.viewerCount());
  }
}

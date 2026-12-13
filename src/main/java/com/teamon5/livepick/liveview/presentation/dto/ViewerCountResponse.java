package com.teamon5.livepick.liveview.presentation.dto;

import com.teamon5.livepick.liveview.application.dto.ViewerCountResult;

public record ViewerCountResponse(long viewerCount, long visitorCount) {

  public static ViewerCountResponse from(ViewerCountResult result) {
    return new ViewerCountResponse(result.viewerCount(), result.visitorCount());
  }
}
